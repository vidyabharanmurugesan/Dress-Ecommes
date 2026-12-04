const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const SELLER_UID = "seller_101";
const BUYER_UID = "buyer_202";
const OTHER_UID = "stranger_303";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, role = "seller") {
  const now = new Date(Date.now() - 5000);
  return {
    userId: uid,
    displayName: role === "seller" ? "Ananya Verma" : "Kavita Nair",
    email: role === "seller" ? "ananya@kashilooms.in" : "kavita.nair@gmail.com",
    shopName: role === "seller" ? "Kashi Heritage Looms" : "Home Delivery",
    address: role === "seller" ? "18 Dashashwamedh Road, Varanasi" : "42 Indiranagar 100ft Rd, Bengaluru",
    city: role === "seller" ? "Varanasi" : "Bengaluru",
    phone: "+919876543210",
    role,
    brandLogoKey: role === "seller" ? "lotus_loom" : "",
    latitude: role === "seller" ? 25.3176 : 0.0,
    longitude: role === "seller" ? 82.9739 : 0.0,
    mapLocationLabel: role === "seller" ? "Chowk Textile Market, Varanasi" : "",
    createdAt: now,
    updatedAt: now,
  };
}

function validSareePayload(sellerId, published = true) {
  const now = new Date(Date.now() - 5000);
  return {
    sellerId,
    sellerShopName: "Kashi Heritage Looms",
    sellerBrandLogoKey: "lotus_loom",
    sellerEmail: "ananya@kashilooms.in",
    sellerAddress: "18 Dashashwamedh Road, Varanasi",
    title: "Royal Banarasi Katan Silk",
    fabric: "Banarasi Silk",
    weaveOrigin: "Varanasi",
    colorName: "Sindoor Crimson",
    blouseIncluded: true,
    price: 8800,
    originalPrice: 12400,
    stockCount: 12,
    addedStockCount: 12,
    published,
    imageKey: "banarasi_crimson",
    description: "Handwoven kadhua gold zari motifs with rich pallu.",
    sellerLatitude: 25.3176,
    sellerLongitude: 82.9739,
    sellerMapLocation: "Chowk Textile Market, Varanasi",
    createdAt: now,
    updatedAt: now,
  };
}

function validOrderPayload(sareeId, sellerId, buyerId) {
  const now = new Date(Date.now() - 4000);
  return {
    orderNumber: "SB-1042",
    sareeId,
    sareeTitle: "Royal Banarasi Katan Silk",
    sareeImageKey: "banarasi_crimson",
    sellerId,
    sellerShopName: "Kashi Heritage Looms",
    sellerBrandLogoKey: "lotus_loom",
    buyerId,
    buyerName: "Kavita Nair",
    buyerEmail: "kavita.nair@gmail.com",
    buyerPhone: "+919811223344",
    deliveryAddress: "42 Indiranagar 100ft Rd",
    deliveryCity: "Bengaluru",
    quantity: 2,
    unitPrice: 8800,
    totalAmount: 17600,
    status: "pending",
    sellerNote: "",
    createdAt: now,
    updatedAt: now,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: denied across users, sarees, orders, and wishlist", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(SELLER_UID).get());
  await assertFails(unauthDb.collection("sarees").where("published", "==", true).get());
  await assertFails(unauthDb.collection("orders").where("sellerId", "==", SELLER_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(SELLER_UID).set(validProfilePayload(SELLER_UID, "seller"))
  );
});

test("Users collection: role is strictly immutable after signup and isolated across accounts", async () => {
  const sellerDb = testEnv.authenticatedContext(SELLER_UID).firestore();
  const buyerDb = testEnv.authenticatedContext(BUYER_UID).firestore();

  await assertSucceeds(
    sellerDb.collection("users").doc(SELLER_UID).set(validProfilePayload(SELLER_UID, "seller"))
  );
  await assertSucceeds(
    buyerDb.collection("users").doc(BUYER_UID).set(validProfilePayload(BUYER_UID, "buyer"))
  );

  // Valid profile edit (city) succeeds
  await assertSucceeds(
    sellerDb.collection("users").doc(SELLER_UID).update({
      city: "Jaipur",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Role escalation / switching MUST fail
  await assertFails(
    sellerDb.collection("users").doc(SELLER_UID).update({
      role: "buyer",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    buyerDb.collection("users").doc(BUYER_UID).update({
      role: "seller",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read/write denied
  await assertFails(buyerDb.collection("users").doc(SELLER_UID).get());
});

test("Sarees & Wishlist: only Seller accounts can create/edit sarees; only Buyer accounts can wishlist", async () => {
  const sellerDb = testEnv.authenticatedContext(SELLER_UID).firestore();
  const buyerDb = testEnv.authenticatedContext(BUYER_UID).firestore();

  await assertSucceeds(
    sellerDb.collection("users").doc(SELLER_UID).set(validProfilePayload(SELLER_UID, "seller"))
  );
  await assertSucceeds(
    buyerDb.collection("users").doc(BUYER_UID).set(validProfilePayload(BUYER_UID, "buyer"))
  );

  // Seller creates published & draft sarees
  await assertSucceeds(
    sellerDb.collection("sarees").doc("saree_pub").set(validSareePayload(SELLER_UID, true))
  );
  await assertSucceeds(
    sellerDb.collection("sarees").doc("saree_draft").set(validSareePayload(SELLER_UID, false))
  );

  // Buyer CANNOT create a saree (role enforcement!)
  await assertFails(
    buyerDb.collection("sarees").doc("saree_buyer").set(validSareePayload(BUYER_UID, true))
  );

  // Buyer queries published sarees cleanly; cannot read drafts or unfiltered
  await assertSucceeds(buyerDb.collection("sarees").where("published", "==", true).get());
  await assertFails(buyerDb.collection("sarees").doc("saree_draft").get());
  await assertFails(buyerDb.collection("sarees").get());

  // Seller queries own sarees cleanly
  await assertSucceeds(sellerDb.collection("sarees").where("sellerId", "==", SELLER_UID).get());

  // Buyer wishlist subcollection: Buyer succeeds, Seller fails
  const now = new Date(Date.now() - 1000);
  await assertSucceeds(
    buyerDb.collection("users").doc(BUYER_UID).collection("wishlist").doc("saree_pub").set({
      sareeId: "saree_pub",
      title: "Royal Banarasi Katan Silk",
      sellerShopName: "Kashi Heritage Looms",
      price: 8800,
      imageKey: "banarasi_crimson",
      createdAt: now,
    })
  );
  await assertSucceeds(
    buyerDb.collection("users").doc(BUYER_UID).collection("wishlist").get()
  );
  await assertFails(
    sellerDb.collection("users").doc(SELLER_UID).collection("wishlist").doc("saree_pub").set({
      sareeId: "saree_pub",
      title: "Royal Banarasi Katan Silk",
      sellerShopName: "Kashi Heritage Looms",
      price: 8800,
      imageKey: "banarasi_crimson",
      createdAt: now,
    })
  );
});

test("Orders: only Buyer accounts can book orders; only Seller accounts can fulfill them", async () => {
  const sellerDb = testEnv.authenticatedContext(SELLER_UID).firestore();
  const buyerDb = testEnv.authenticatedContext(BUYER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();

  await assertSucceeds(
    sellerDb.collection("users").doc(SELLER_UID).set(validProfilePayload(SELLER_UID, "seller"))
  );
  await assertSucceeds(
    buyerDb.collection("users").doc(BUYER_UID).set(validProfilePayload(BUYER_UID, "buyer"))
  );
  await assertSucceeds(
    sellerDb.collection("sarees").doc("saree_1").set(validSareePayload(SELLER_UID, true))
  );

  // Seller CANNOT create an order on Buyer endpoint
  await assertFails(
    sellerDb.collection("orders").doc("ord_seller_self").set(
      validOrderPayload("saree_1", SELLER_UID, SELLER_UID)
    )
  );

  // Buyer cannot tamper with unitPrice or totalAmount
  await assertFails(
    buyerDb.collection("orders").doc("ord_bad_price").set({
      ...validOrderPayload("saree_1", SELLER_UID, BUYER_UID),
      unitPrice: 100,
      totalAmount: 200,
    })
  );

  // Valid Buyer order succeeds
  await assertSucceeds(
    buyerDb.collection("orders").doc("ord_1").set(
      validOrderPayload("saree_1", SELLER_UID, BUYER_UID)
    )
  );

  // Matching role queries succeed
  await assertSucceeds(sellerDb.collection("orders").where("sellerId", "==", SELLER_UID).get());
  await assertSucceeds(buyerDb.collection("orders").where("buyerId", "==", BUYER_UID).get());

  // Unrelated stranger cannot read
  await assertFails(otherDb.collection("orders").doc("ord_1").get());

  // Buyer CANNOT confirm their own order
  await assertFails(
    buyerDb.collection("orders").doc("ord_1").update({
      status: "confirmed",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Seller fulfills pending -> confirmed -> dispatched -> delivered
  await assertSucceeds(
    sellerDb.collection("orders").doc("ord_1").update({
      status: "confirmed",
      sellerNote: "Packed in zari box",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    sellerDb.collection("orders").doc("ord_1").update({
      status: "dispatched",
      sellerNote: "BlueDart AWB #99102",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    sellerDb.collection("orders").doc("ord_1").update({
      status: "delivered",
      sellerNote: "Delivered",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state lock
  await assertFails(
    sellerDb.collection("orders").doc("ord_1").update({
      status: "cancelled",
      sellerNote: "Attempt post-delivery cancel",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Buyer can cancel pending order
  await assertSucceeds(
    buyerDb.collection("orders").doc("ord_2").set(
      validOrderPayload("saree_1", SELLER_UID, BUYER_UID)
    )
  );
  await assertSucceeds(
    buyerDb.collection("orders").doc("ord_2").update({
      status: "cancelled",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Brand logo: only Seller accounts can upload/store a brand logo; Buyers and malformed logos are rejected", async () => {
  const sellerDb = testEnv.authenticatedContext(SELLER_UID).firestore();
  const buyerDb = testEnv.authenticatedContext(BUYER_UID).firestore();
  const uploadedLogoUri = "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD/";

  // Buyer CANNOT sign up with a preset or uploaded brand logo
  await assertFails(
    buyerDb.collection("users").doc(BUYER_UID).set({
      ...validProfilePayload(BUYER_UID, "buyer"),
      brandLogoKey: "lotus_loom",
    })
  );
  await assertFails(
    buyerDb.collection("users").doc(BUYER_UID).set({
      ...validProfilePayload(BUYER_UID, "buyer"),
      brandLogoKey: uploadedLogoUri,
    })
  );

  // Buyer signs up cleanly with empty brandLogoKey, then CANNOT update it to non-empty
  await assertSucceeds(
    buyerDb.collection("users").doc(BUYER_UID).set(validProfilePayload(BUYER_UID, "buyer"))
  );
  await assertFails(
    buyerDb.collection("users").doc(BUYER_UID).update({
      brandLogoKey: uploadedLogoUri,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Seller CANNOT upload malformed or oversized (>32000 chars) brand logo
  await assertFails(
    sellerDb.collection("users").doc(SELLER_UID).set({
      ...validProfilePayload(SELLER_UID, "seller"),
      brandLogoKey: "https://example.com/logo.png",
    })
  );
  await assertFails(
    sellerDb.collection("users").doc(SELLER_UID).set({
      ...validProfilePayload(SELLER_UID, "seller"),
      brandLogoKey: "data:image/jpeg;base64," + "A".repeat(32005),
    })
  );

  // Seller signs up cleanly with uploaded brand logo and syncs it to saree & buyer order
  await assertSucceeds(
    sellerDb.collection("users").doc(SELLER_UID).set({
      ...validProfilePayload(SELLER_UID, "seller"),
      brandLogoKey: uploadedLogoUri,
    })
  );
  await assertSucceeds(
    sellerDb.collection("sarees").doc("saree_logo").set({
      ...validSareePayload(SELLER_UID, true),
      sellerBrandLogoKey: uploadedLogoUri,
    })
  );
  await assertSucceeds(
    buyerDb.collection("orders").doc("ord_logo").set({
      ...validOrderPayload("saree_logo", SELLER_UID, BUYER_UID),
      sellerBrandLogoKey: uploadedLogoUri,
    })
  );
});

test("Product image: Seller can upload/edit custom product photos; Buyers, URLs, and oversized images are rejected", async () => {
  const sellerDb = testEnv.authenticatedContext(SELLER_UID).firestore();
  const buyerDb = testEnv.authenticatedContext(BUYER_UID).firestore();
  const uploadedProductPhoto = "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD/";

  await assertSucceeds(
    sellerDb.collection("users").doc(SELLER_UID).set(validProfilePayload(SELLER_UID, "seller"))
  );
  await assertSucceeds(
    buyerDb.collection("users").doc(BUYER_UID).set(validProfilePayload(BUYER_UID, "buyer"))
  );

  // Seller cannot use external URLs or oversized (>160000 chars) product images
  await assertFails(
    sellerDb.collection("sarees").doc("saree_bad_url").set({
      ...validSareePayload(SELLER_UID, true),
      imageKey: "https://example.com/saree.jpg",
    })
  );
  await assertFails(
    sellerDb.collection("sarees").doc("saree_too_big").set({
      ...validSareePayload(SELLER_UID, true),
      imageKey: "data:image/jpeg;base64," + "A".repeat(160005),
    })
  );

  // Buyer cannot create a saree with a custom product image
  await assertFails(
    buyerDb.collection("sarees").doc("saree_buyer_img").set({
      ...validSareePayload(BUYER_UID, true),
      imageKey: uploadedProductPhoto,
    })
  );

  // Seller creates saree with manually uploaded photo, Buyer wishlists and orders it cleanly
  await assertSucceeds(
    sellerDb.collection("sarees").doc("saree_custom_img").set({
      ...validSareePayload(SELLER_UID, true),
      imageKey: uploadedProductPhoto,
    })
  );
  await assertSucceeds(
    buyerDb.collection("users").doc(BUYER_UID).collection("wishlist").doc("saree_custom_img").set({
      sareeId: "saree_custom_img",
      title: "Royal Banarasi Katan Silk",
      sellerShopName: "Kashi Heritage Looms",
      price: 8800,
      imageKey: uploadedProductPhoto,
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    buyerDb.collection("orders").doc("ord_custom_img").set({
      ...validOrderPayload("saree_custom_img", SELLER_UID, BUYER_UID),
      sareeImageKey: uploadedProductPhoto,
    })
  );
});

test("Reviews & Ratings: buyers can add/edit/delete only their own review on published sarees; tampering fails", async () => {
  const sellerDb = testEnv.authenticatedContext(SELLER_UID).firestore();
  const buyerDb = testEnv.authenticatedContext(BUYER_UID).firestore();
  const buyer2Uid = "buyer_204";
  const buyer2Db = testEnv.authenticatedContext(buyer2Uid).firestore();

  await assertSucceeds(
    sellerDb.collection("users").doc(SELLER_UID).set(validProfilePayload(SELLER_UID, "seller"))
  );
  await assertSucceeds(
    buyerDb.collection("users").doc(BUYER_UID).set(validProfilePayload(BUYER_UID, "buyer"))
  );
  await assertSucceeds(
    buyer2Db.collection("users").doc(buyer2Uid).set(validProfilePayload(buyer2Uid, "buyer"))
  );

  // Seller cannot seed fake non-empty reviews upon saree creation
  await assertFails(
    sellerDb.collection("sarees").doc("saree_fake_rev").set({
      ...validSareePayload(SELLER_UID, true),
      reviewCount: 1,
      averageRating: 5,
      reviews: {
        [BUYER_UID]: {
          buyerId: BUYER_UID,
          buyerName: "Kavita Nair",
          rating: 5,
          comment: "Amazing weave!",
          updatedAtMillis: Date.now() - 1000,
        },
      },
    })
  );

  // Legacy saree without reviews map + draft saree
  await assertSucceeds(
    sellerDb.collection("sarees").doc("saree_pub_rev").set(validSareePayload(SELLER_UID, true))
  );
  await assertSucceeds(
    sellerDb.collection("sarees").doc("saree_draft_rev").set(validSareePayload(SELLER_UID, false))
  );

  const now1 = new Date(Date.now() - 2000);
  const buyer1Review = {
    buyerId: BUYER_UID,
    buyerName: "Kavita Nair",
    rating: 5,
    comment: "Pure Banarasi silk with radiant gold zari pallu.",
    updatedAtMillis: Date.now() - 2000,
  };

  // Buyer 1 submits a 5-star review on published saree (even if document lacked 'reviews' initially)
  await assertSucceeds(
    buyerDb.collection("sarees").doc("saree_pub_rev").update({
      reviews: { [BUYER_UID]: buyer1Review },
      averageRating: 5.0,
      reviewCount: 1,
      updatedAt: now1,
    })
  );

  // Buyer CANNOT submit invalid rating (0 or 6), short comment (<3 chars), or tamper with price/stockCount
  await assertFails(
    buyerDb.collection("sarees").doc("saree_pub_rev").update({
      reviews: {
        [BUYER_UID]: { ...buyer1Review, rating: 6 },
      },
      averageRating: 5.0,
      reviewCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    buyerDb.collection("sarees").doc("saree_pub_rev").update({
      reviews: {
        [BUYER_UID]: { ...buyer1Review, comment: "Ok" },
      },
      averageRating: 5.0,
      reviewCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    buyerDb.collection("sarees").doc("saree_pub_rev").update({
      price: 100,
      reviews: { [BUYER_UID]: buyer1Review },
      averageRating: 5.0,
      reviewCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Buyer CANNOT review an unpublished draft saree
  await assertFails(
    buyerDb.collection("sarees").doc("saree_draft_rev").update({
      reviews: { [BUYER_UID]: buyer1Review },
      averageRating: 5.0,
      reviewCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Seller CANNOT submit a buyer review on a saree
  await assertFails(
    sellerDb.collection("sarees").doc("saree_pub_rev").update({
      reviews: {
        [BUYER_UID]: buyer1Review,
        [SELLER_UID]: {
          buyerId: SELLER_UID,
          buyerName: "Ananya Verma",
          rating: 5,
          comment: "Best saree in my own boutique!",
          updatedAtMillis: Date.now() - 1000,
        },
      },
      averageRating: 5.0,
      reviewCount: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Buyer 2 adds a 3-star review without altering Buyer 1's entry
  const buyer2Review = {
    buyerId: buyer2Uid,
    buyerName: "Meera Iyer",
    rating: 3,
    comment: "Lovely weave, delivery took one extra day.",
    updatedAtMillis: Date.now() - 1000,
  };
  await assertSucceeds(
    buyer2Db.collection("sarees").doc("saree_pub_rev").update({
      reviews: {
        [BUYER_UID]: buyer1Review,
        [buyer2Uid]: buyer2Review,
      },
      averageRating: 4.0,
      reviewCount: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Buyer 2 CANNOT overwrite or delete Buyer 1's review
  await assertFails(
    buyer2Db.collection("sarees").doc("saree_pub_rev").update({
      reviews: {
        [BUYER_UID]: { ...buyer1Review, rating: 1, comment: "Tampered text" },
        [buyer2Uid]: buyer2Review,
      },
      averageRating: 2.0,
      reviewCount: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    buyer2Db.collection("sarees").doc("saree_pub_rev").update({
      reviews: { [buyer2Uid]: buyer2Review },
      averageRating: 3.0,
      reviewCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Buyer 1 updates their own review rating, then deletes only their own review
  await assertSucceeds(
    buyerDb.collection("sarees").doc("saree_pub_rev").update({
      reviews: {
        [BUYER_UID]: { ...buyer1Review, rating: 4, comment: "Updated: gorgeous drape and blouse!" },
        [buyer2Uid]: buyer2Review,
      },
      averageRating: 3.5,
      reviewCount: 2,
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    buyerDb.collection("sarees").doc("saree_pub_rev").update({
      reviews: { [buyer2Uid]: buyer2Review },
      averageRating: 3.0,
      reviewCount: 1,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("WhatsApp contact: sellers can publish & update sellerPhone on sarees; buyers include sellerPhone on orders without tampering", async () => {
  const sellerDb = testEnv.authenticatedContext(SELLER_UID).firestore();
  const buyerDb = testEnv.authenticatedContext(BUYER_UID).firestore();

  await assertSucceeds(
    sellerDb.collection("users").doc(SELLER_UID).set(validProfilePayload(SELLER_UID, "seller"))
  );
  await assertSucceeds(
    buyerDb.collection("users").doc(BUYER_UID).set(validProfilePayload(BUYER_UID, "buyer"))
  );

  // Oversized sellerPhone (>20 chars) rejected
  await assertFails(
    sellerDb.collection("sarees").doc("saree_bad_phone").set({
      ...validSareePayload(SELLER_UID, true),
      sellerPhone: "+919876543210123456789",
    })
  );

  // Seller creates saree with WhatsApp phone and updates sellerPhone cleanly
  await assertSucceeds(
    sellerDb.collection("sarees").doc("saree_wa").set({
      ...validSareePayload(SELLER_UID, true),
      sellerPhone: "+919876543210",
    })
  );
  await assertSucceeds(
    sellerDb.collection("sarees").doc("saree_wa").update({
      sellerPhone: "+919988776655",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Buyer CANNOT tamper with sellerPhone on saree document
  await assertFails(
    buyerDb.collection("sarees").doc("saree_wa").update({
      sellerPhone: "+911111111111",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Buyer places order carrying sellerPhone for WhatsApp follow-up
  await assertSucceeds(
    buyerDb.collection("orders").doc("ord_wa").set({
      ...validOrderPayload("saree_wa", SELLER_UID, BUYER_UID),
      sellerPhone: "+919988776655",
    })
  );
});

function validSellerProfilePayload(sellerId) {
  const now = new Date(Date.now() - 4000);
  return {
    sellerId,
    ownerName: "Ananya Verma",
    businessName: "Kashi Heritage Looms",
    tagline: "Pure handloom Banarasi silk direct from Varanasi weavers",
    bio: "Three generations of master karigars weaving Katan silk and real zari heirlooms.",
    specialtyWeaves: "Banarasi Silk, Organza, Tissue Silk",
    yearsInBusiness: 28,
    gstNumber: "09AABCU9603R1ZM",
    contactEmail: "ananya@kashilooms.in",
    phone: "+919876543210",
    whatsappNumber: "+919876543210",
    websiteUrl: "https://kashilooms.in",
    instagramHandle: "@kashilooms",
    businessAddress: "18 Dashashwamedh Road, Chowk",
    city: "Varanasi",
    state: "Uttar Pradesh",
    pincode: "221001",
    businessHours: "Mon-Sat, 10:00 AM - 8:00 PM",
    brandLogoKey: "lotus_loom",
    latitude: 25.3176,
    longitude: 82.9739,
    mapLocationLabel: "Chowk Textile Market, Varanasi",
    createdAt: now,
    updatedAt: now,
  };
}

test("SellerProfiles collection: only Sellers can create/update/delete own profile; Buyers can get but not list/tamper", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const sellerDb = testEnv.authenticatedContext(SELLER_UID).firestore();
  const buyerDb = testEnv.authenticatedContext(BUYER_UID).firestore();
  const otherSellerUid = "seller_909";
  const otherSellerDb = testEnv.authenticatedContext(otherSellerUid).firestore();

  await assertSucceeds(
    sellerDb.collection("users").doc(SELLER_UID).set(validProfilePayload(SELLER_UID, "seller"))
  );
  await assertSucceeds(
    otherSellerDb.collection("users").doc(otherSellerUid).set(validProfilePayload(otherSellerUid, "seller"))
  );
  await assertSucceeds(
    buyerDb.collection("users").doc(BUYER_UID).set(validProfilePayload(BUYER_UID, "buyer"))
  );

  // Unauthenticated cannot read or write sellerProfiles
  await assertFails(unauthDb.collection("sellerProfiles").doc(SELLER_UID).get());
  await assertFails(
    unauthDb.collection("sellerProfiles").doc(SELLER_UID).set(validSellerProfilePayload(SELLER_UID))
  );

  // Buyer CANNOT create a seller profile even under their own UID
  await assertFails(
    buyerDb.collection("sellerProfiles").doc(BUYER_UID).set(validSellerProfilePayload(BUYER_UID))
  );

  // Invalid yearsInBusiness (> 200) or brandLogoKey rejected
  await assertFails(
    sellerDb.collection("sellerProfiles").doc(SELLER_UID).set({
      ...validSellerProfilePayload(SELLER_UID),
      yearsInBusiness: 250,
    })
  );
  await assertFails(
    sellerDb.collection("sellerProfiles").doc(SELLER_UID).set({
      ...validSellerProfilePayload(SELLER_UID),
      brandLogoKey: "https://example.com/bad.png",
    })
  );

  // Seller creates their own boutique profile cleanly
  await assertSucceeds(
    sellerDb.collection("sellerProfiles").doc(SELLER_UID).set(validSellerProfilePayload(SELLER_UID))
  );

  // Signed-in Buyer CAN get the Seller's profile by sellerId, and Seller can query own profile
  await assertSucceeds(buyerDb.collection("sellerProfiles").doc(SELLER_UID).get());
  await assertSucceeds(
    sellerDb.collection("sellerProfiles").where("sellerId", "==", SELLER_UID).get()
  );

  // Unfiltered collection list is denied
  await assertFails(buyerDb.collection("sellerProfiles").get());

  // Seller partially updates mutable fields cleanly
  await assertSucceeds(
    sellerDb.collection("sellerProfiles").doc(SELLER_UID).update({
      tagline: "Handwoven Banarasi & Zari Heirlooms since 1998",
      whatsappNumber: "+919988776655",
      yearsInBusiness: 29,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt or sellerId cannot be mutated
  await assertFails(
    sellerDb.collection("sellerProfiles").doc(SELLER_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Another Seller CANNOT update or delete this Seller's profile
  await assertFails(
    otherSellerDb.collection("sellerProfiles").doc(SELLER_UID).update({
      businessName: "Hijacked Looms",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(otherSellerDb.collection("sellerProfiles").doc(SELLER_UID).delete());

  // Owner Seller CAN delete their profile
  await assertSucceeds(sellerDb.collection("sellerProfiles").doc(SELLER_UID).delete());
});


