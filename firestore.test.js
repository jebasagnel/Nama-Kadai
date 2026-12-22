const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

function validProfile(uid, now) {
  return {
    userId: uid,
    ownerName: "Karthik",
    restaurantName: "Mylapore Tiffin",
    mobileNumber: "9840012345",
    language: "ENGLISH",
    businessDayEndMinutes: 60,
    pendingBusinessDayEndMinutes: 60,
    pendingBusinessDayEffectiveDate: "",
    setupCompleted: true,
    settingsPinHash: "",
    upiQrBase64: "",
    createdAt: now,
    updatedAt: now,
  };
}

function validOrder(now) {
  return {
    requestId: "req_order_1",
    orderType: "DINE_IN",
    status: "ORDERED",
    tableId: "table_1",
    tableName: "Table 1",
    peopleCount: 2,
    takeawayCode: "",
    takeawayNumber: 0,
    customerName: "Ravi",
    businessDate: "2026-11-28",
    lines: [
      {
        itemId: "item_1",
        itemName: "Filter Coffee",
        categoryId: "cat_1",
        categoryName: "Beverages",
        unitPricePaise: 3000,
        quantity: 2,
      },
    ],
    totalPaise: 6000,
    paymentMethod: "",
    amountReceivedPaise: 0,
    paymentRequestId: "",
    collected: false,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user cannot read or write any restaurant collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, now)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("orders").get());
});

test("Authenticated owner profile CRUD and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, now)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      restaurantName: "Adyar Coffee",
      upiId: "adyar@okaxis",
      biometricEnabled: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field & future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      restaurantName: "Bad Time",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ restaurantName: "Hacked", updatedAt: now }));
});

test("Categories, Items, and Tables enforce bounds and reject @DocumentId id field", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("categories").doc("cat_1").set({
      name: "Veg curry",
      sortOrder: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("categories").doc("cat_2").set({
      id: "cat_2",
      name: "Extra id",
      sortOrder: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("items").doc("item_1").set({
      categoryId: "cat_1",
      name: "Filter Coffee",
      pricePaise: 3000,
      active: true,
      archived: false,
      photoBase64: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tables").doc("table_1").set({
      name: "Table 1",
      totalSeats: 4,
      occupiedSeats: 2,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Occupied seats cannot exceed totalSeats
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tables").doc("table_1").update({
      occupiedSeats: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Orders enforce Ordered -> Completed/Cancelled terminal lock and allowlisted mutations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_1").set(validOrder(now))
  );

  // Add item while ORDERED
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_1").update({
      lines: [
        {
          itemId: "item_1",
          itemName: "Filter Coffee",
          categoryId: "cat_1",
          categoryName: "Beverages",
          unitPricePaise: 3000,
          quantity: 3,
        },
      ],
      totalPaise: 9000,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Complete payment
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_1").update({
      status: "COMPLETED",
      paymentMethod: "CASH",
      amountReceivedPaise: 10000,
      paymentRequestId: "pay_1",
      collected: true,
      paidAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state locking: cannot modify or cancel once COMPLETED
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_1").update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_1").update({
      totalPaise: 100,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Merged-table dine-in orders support multi-table seatAllocations and mid-order seat merge", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  const mergedOrder = {
    ...validOrder(now),
    requestId: "req_merged_1",
    tableId: "table_1",
    tableName: "Table 1 + Table 3 + Table 4",
    peopleCount: 6,
    seatAllocations: [
      { tableId: "table_1", tableName: "Table 1", seatsCount: 3 },
      { tableId: "table_3", tableName: "Table 3", seatsCount: 2 },
      { tableId: "table_4", tableName: "Table 4", seatsCount: 1 },
    ],
  };

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_merged_1").set(mergedOrder)
  );

  // Mid-order merge adding another table while ORDERED
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_merged_1").update({
      tableId: "table_1",
      tableName: "Table 1 + Table 3 + Table 4 + Table 5",
      peopleCount: 8,
      seatAllocations: [
        ...mergedOrder.seatAllocations,
        { tableId: "table_5", tableName: "Table 5", seatsCount: 2 },
      ],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Dine-in orders support optional linkedSeats creation and linking/unlinking updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  const linkedOrder = {
    ...validOrder(now),
    requestId: "req_linked_1",
    tableId: "table_1",
    tableName: "Table 1",
    peopleCount: 5,
    seatAllocations: [
      { tableId: "table_1", tableName: "Table 1", seatsCount: 2 },
      { tableId: "table_3", tableName: "Table 3", seatsCount: 2 },
      { tableId: "table_4", tableName: "Table 4", seatsCount: 1 },
    ],
    linkedSeats: [
      { tableId: "table_3", tableName: "Table 3", chairId: "table_3_seat_0", chairLabel: "Seat 1" },
      { tableId: "table_3", tableName: "Table 3", chairId: "table_3_seat_1", chairLabel: "Seat 2" },
      { tableId: "table_4", tableName: "Table 4", chairId: "table_4_seat_0", chairLabel: "Seat 1" },
    ],
  };

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_linked_1").set(linkedOrder)
  );

  // Unlink one seat from Table 4
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_linked_1").update({
      tableId: "table_1",
      tableName: "Table 1",
      peopleCount: 4,
      seatAllocations: [
        { tableId: "table_1", tableName: "Table 1", seatsCount: 2 },
        { tableId: "table_3", tableName: "Table 3", seatsCount: 2 },
      ],
      linkedSeats: [
        { tableId: "table_3", tableName: "Table 3", chairId: "table_3_seat_0", chairLabel: "Seat 1" },
        { tableId: "table_3", tableName: "Table 3", chairId: "table_3_seat_1", chairLabel: "Seat 2" },
      ],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Email allowlist helper allows verified listed emails (case-insensitive) and blocks unlisted or unverified emails", async () => {
  const baseRules = fs.readFileSync("./firestore.rules", "utf8");
  const populatedRules = baseRules.replace(
    /function allowedEmails\(\) \{\s*return \[[\s\S]*?\];\s*\}/,
    "function allowedEmails() {\n      return [\n        'owner@gmail.com',\n        'cashier@gmail.com'\n      ];\n    }"
  );

  const allowlistEnv = await initializeTestEnvironment({
    projectId: `${PROJECT_ID}-allowlist`,
    firestore: {
      rules: populatedRules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });

  try {
    const now = new Date(Date.now() - 2000);
    const verifiedOwnerDb = allowlistEnv
      .authenticatedContext(ALICE_UID, { email: "Owner@Gmail.com", email_verified: true })
      .firestore();
    const unverifiedOwnerDb = allowlistEnv
      .authenticatedContext(ALICE_UID, { email: "owner@gmail.com", email_verified: false })
      .firestore();
    const unlistedUserDb = allowlistEnv
      .authenticatedContext(BOB_UID, { email: "other@gmail.com", email_verified: true })
      .firestore();

    await assertSucceeds(
      verifiedOwnerDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, now))
    );
    await assertFails(unverifiedOwnerDb.collection("users").doc(ALICE_UID).get());
    await assertFails(
      unlistedUserDb.collection("users").doc(BOB_UID).set(validProfile(BOB_UID, now))
    );
  } finally {
    await allowlistEnv.cleanup();
  }
});

test("Orders support pre-payment totalPaise adjustment while ORDERED and reject invalid bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  const lines = [
    {
      itemId: "item_1",
      itemName: "Filter Coffee",
      categoryId: "cat_1",
      categoryName: "Beverages",
      unitPricePaise: 5000,
      quantity: 3,
    },
  ];

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_edited_1").set({
      ...validOrder(now),
      requestId: "req_edited_1",
      orderType: "TAKEAWAY",
      tableId: "",
      tableName: "",
      peopleCount: 0,
      takeawayCode: "T-001",
      takeawayNumber: 1,
      lines,
      totalPaise: 15000,
    })
  );

  // Discount final bill from ₹150 to ₹140 while ORDERED
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_edited_1").update({
      lines,
      totalPaise: 14000,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Out-of-bounds totalPaise must be rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_edited_1").update({
      lines,
      totalPaise: 100000000,
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // Settle payment after pre-payment total adjustment
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_edited_1").update({
      status: "COMPLETED",
      paymentMethod: "UPI",
      amountReceivedPaise: 14000,
      paymentRequestId: "pay_edited_1",
      collected: true,
      paidAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Orders support SPLIT payment settlement with cashAmount and upiAmount and reject negative split amounts", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_split_bad").set({
      ...validOrder(now),
      requestId: "req_split_bad",
      totalPaise: 10000,
    })
  );

  // Reject negative split amount
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_split_bad").update({
      status: "COMPLETED",
      paymentMethod: "SPLIT",
      cashAmount: -10,
      upiAmount: 110,
      amountReceivedPaise: 10000,
      paymentRequestId: "pay_split_bad",
      collected: true,
      paidAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_split_ok").set({
      ...validOrder(now),
      requestId: "req_split_ok",
      totalPaise: 10000,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_split_ok").update({
      status: "COMPLETED",
      paymentMethod: "SPLIT",
      cashAmount: 40,
      upiAmount: 60,
      amountReceivedPaise: 10000,
      paymentRequestId: "pay_split_ok",
      collected: true,
      paidAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Preview audits accept isolated ai_studio_preview writes only and block reads/deletes/prod-tampering", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  const sessionId = "preview_session_abc123";

  await assertSucceeds(
    unauthDb.collection("preview_audits").doc(sessionId).set({
      env: "ai_studio_preview",
      previewSessionId: sessionId,
      actionType: "PREVIEW_APP_READY",
      clientTimestampMillis: Date.now() - 1000,
      timestamp: now,
      detail: "Loaded home",
    })
  );

  await assertSucceeds(
    unauthDb.collection("preview_audits").doc(sessionId).collection("events").doc("evt_1").set({
      env: "ai_studio_preview",
      previewSessionId: sessionId,
      actionType: "PREVIEW_CREATE_ORDER",
      clientTimestampMillis: Date.now() - 1000,
      timestamp: now,
    })
  );

  // Reading or deleting preview_audits must be denied
  await assertFails(unauthDb.collection("preview_audits").doc(sessionId).get());
  await assertFails(unauthDb.collection("preview_audits").doc(sessionId).delete());

  // Non-preview env or mismatched sessionId must be denied
  await assertFails(
    unauthDb.collection("preview_audits").doc(sessionId).set({
      env: "release",
      previewSessionId: sessionId,
      actionType: "TAMPER",
      clientTimestampMillis: Date.now() - 1000,
      timestamp: now,
    })
  );
  await assertFails(
    unauthDb.collection("preview_audits").doc("invalid_prefix").set({
      env: "ai_studio_preview",
      previewSessionId: "invalid_prefix",
      actionType: "TAMPER",
      clientTimestampMillis: Date.now() - 1000,
      timestamp: now,
    })
  );

  // Production /users collections remain locked to unauthenticated clients
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, now)));
});



