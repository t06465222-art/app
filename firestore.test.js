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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, created, updated) {
  return {
    userId: uid,
    displayName: "Amina Tariq",
    preferredCurrencyCode: "PKR",
    quietAnonymousDefault: true,
    hasCompletedOnboarding: true,
    monthlyGivingGoalUsd: 100.0,
    reminderCadence: "WEEKLY",
    notificationsEnabled: true,
    recurringRemindersEnabled: true,
    supportedCampaignUpdatesEnabled: true,
    worldReliefUpdatesEnabled: true,
    userWalletUsd: 250.0,
    adminPoolUsd: 45.0,
    adminWalletId: "QR-ADMIN-WALLET-01",
    adminPayoutChannel: "JAZZCASH",
    adminAccountTitle: "Quiet Relief Admin Trust",
    adminBankName: "JazzCash Mobile Wallet",
    adminAccountNumber: "03001234567",
    createdAt: created,
    updatedAt: updated,
  };
}

function validDonationPayload(uid, created, updated) {
  return {
    userId: uid,
    campaignId: "cmp_widow_ration",
    campaignTitle: "Widow Ration & Household Sustenance",
    originalCurrencyCode: "PKR",
    originalAmount: 8912.0,
    operationalTipOriginal: 0.0,
    fxRateToUsd: 278.5,
    settledUsd: 32.0,
    unitsFunded: 1,
    unitLabel: "widow ration parcel",
    frequencyName: "ONE_TIME",
    paymentMethodLabel: "In-App Wallet (1-Click)",
    maskedLastFour: "1CLK",
    quietAnonymous: true,
    dedicationNote: "",
    verificationHash: "a1b2c3d4e5f6a1b2",
    status: "1-Click App Wallet -> Admin Pool",
    timestampMillis: Date.now(),
    paused: false,
    createdAt: created,
    updatedAt: updated,
  };
}

function validPayoutPayload(uid, created) {
  return {
    userId: uid,
    amountUsd: 45.0,
    displayCurrencyCode: "PKR",
    amountDisplayCurrency: 12532.5,
    amountPkr: 12532.5,
    payoutChannel: "MEEZAN_BANK",
    settlementRail: "SBP Raast Instant",
    raastTraceId: "RAAST-2026-991827",
    destinationAccountTitle: "Quiet Relief Admin Trust",
    destinationBankName: "Meezan Bank",
    destinationAccountNumber: "PK36MEZN0002810104829112",
    verificationHash: "9f8e7d6c5b4a3210",
    timestampMillis: Date.now(),
    createdAt: created,
  };
}

function validCampaignPayload(updated) {
  return {
    title: "Widow Ration & Household Sustenance",
    region: "Lahore & Southern Punjab",
    country: "Pakistan",
    partnerName: "Dignity Hearth Pakistan Trust",
    categoryName: "WIDOW_RATION",
    goalUsd: 120000.0,
    raisedUsd: 86400.0,
    unitCostUsd: 32.0,
    unitLabel: "widow ration parcel",
    unitsDelivered: 2700,
    totalUnitsTarget: 3750,
    urgencyName: "CRITICAL",
    verifiedAuditCode: "QR-PAK-2026-WR01",
    activeDonorsCount: 1420,
    updatedAt: updated,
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

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauth.collection("campaigns").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("profile").doc("main").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("donations").doc("QR-1001").set(
      validDonationPayload(ALICE_UID, past, past)
    )
  );
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("payouts").doc("PAY-1001").set(
      validPayoutPayload(ALICE_UID, past)
    )
  );
});

test("Owner profile: valid create and partial update succeed; cross-user and tampered timestamp fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("profile").doc("main").set(
      validProfilePayload(ALICE_UID, created, created)
    )
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("profile").doc("main").update({
      adminPayoutChannel: "EASYPAISA",
      adminBankName: "EasyPaisa Mobile Wallet",
      adminAccountNumber: "03459876543",
      updatedAt: updated,
    })
  );

  // Immutable createdAt cannot be mutated
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("profile").doc("main").update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("profile").doc("secondary").set(
      validProfilePayload(ALICE_UID, new Date(Date.now() + 60000), new Date(Date.now() + 60000))
    )
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("profile").doc("main").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("profile").doc("main").update({
      adminWalletId: "HIJACK-WALLET",
      updatedAt: updated,
    })
  );
});

test("Owner donations & payouts: valid writes and subcollection queries succeed; cross-user and extra id rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 4000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("donations").doc("QR-ABCD1234").set(
      validDonationPayload(ALICE_UID, created, created)
    )
  );

  // List query matching Kotlin repository
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("donations").get()
  );

  // Pause update preserves createdAt & userId
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("donations").doc("QR-ABCD1234").update({
      paused: true,
      status: "Paused Monthly Transfer",
      updatedAt: updated,
    })
  );

  // Reject document containing @DocumentId "id" key in body
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("donations").doc("QR-BAD").set({
      id: "QR-BAD",
      ...validDonationPayload(ALICE_UID, created, created),
    })
  );

  // Pakistani mobile wallet / bank real-time admin payout creation
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("payouts").doc("PAY-PK-001").set(
      validPayoutPayload(ALICE_UID, created)
    )
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("payouts").get()
  );

  // Payouts are immutable (cannot update or delete audit payout records)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("payouts").doc("PAY-PK-001").update({
      amountPkr: 999999.0,
    })
  );

  // Bob cannot list Alice's donations or payouts
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("donations").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("payouts").get());
});

test("Campaigns: authenticated reads and monotonic progress updates succeed; decreasing totals or deletes fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("campaigns").doc("cmp_widow_ration").set(validCampaignPayload(past))
  );

  await assertSucceeds(
    aliceDb.collection("campaigns").doc("cmp_widow_ration").update({
      raisedUsd: 86432.0,
      unitsDelivered: 2701,
      activeDonorsCount: 1421,
      updatedAt: now,
    })
  );

  // Decreasing raisedUsd must fail
  await assertFails(
    aliceDb.collection("campaigns").doc("cmp_widow_ration").update({
      raisedUsd: 100.0,
      unitsDelivered: 2701,
      activeDonorsCount: 1421,
      updatedAt: now,
    })
  );

  // Deleting campaign must fail
  await assertFails(aliceDb.collection("campaigns").doc("cmp_widow_ration").delete());
});
