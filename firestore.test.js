const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";
const ADMIN_UID = "admin_uid_999";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validAccountPayload(uid, ts = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    fsqId: uid === ALICE_UID ? "FSQNOV9826" : "FSQNOV4412",
    referralCode: uid === ALICE_UID ? "FSQNOV9826" : "FSQNOV4412",
    displayName: "Aarav Sharma",
    email: "aarav@example.com",
    themeMode: "DARK",
    language: "EN",
    hapticFeedback: true,
    notificationsEnabled: true,
    defaultPdfQuality: "RECOMMENDED",
    defaultImageFormat: "PNG",
    planTier: "FREE",
    isAdFree: false,
    isBlocked: false,
    subscriptionExpiresAtMs: 0,
    subscriptionCount: 0,
    walletPendingInr: 0,
    walletAvailableInr: 0,
    totalReferrals: 0,
    streakCount: 0,
    streakStatus: "NONE",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validSubscriptionPayload(uid, subId = "FSQSUB_1001", ts = new Date(Date.now() - 2000)) {
  return {
    subscriptionId: subId,
    userId: uid,
    fsqId: "FSQNOV9826",
    userEmail: "aarav@example.com",
    planId: "plan_30d",
    planName: "30 Days Pro",
    durationDays: 30,
    baseAmountInr: 149,
    discountPercent: 25,
    gstPercent: 18,
    gstAmountInr: 26.82,
    processingFeeInr: 0,
    totalPayableInr: 175.82,
    currency: "INR",
    paymentMode: "TEST",
    razorpayOrderId: "",
    razorpayPaymentId: "",
    status: "PENDING",
    startsAtMs: 0,
    expiresAtMs: 0,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validReferralPayload(referrerUid, referredUid, ts = new Date(Date.now() - 2000)) {
  return {
    referrerUid,
    referrerFsqId: "FSQNOV9826",
    referredUid,
    referredFsqId: "FSQNOV4412",
    referralCode: "FSQNOV9826",
    signupBonusInr: 10,
    signupBonusStatus: "IN_PROCESS",
    streakDays: 1,
    streakStatus: "IN_PROGRESS",
    subscriptionCommissionInr: 0,
    eligibilityStartsAtMs: Date.now() - 1000,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validVoucherWithdrawal(uid, ts = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    fsqId: "FSQNOV9826",
    userEmail: "aarav@example.com",
    method: "GIFT_VOUCHER",
    amountInr: 51,
    voucherBrand: "Amazon",
    status: "IN_PROCESS",
    voucherCode: "",
    voucherExpiryDate: "",
    voucherPin: "",
    utrNumber: "",
    adminNote: "",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validBankWithdrawal(uid, ts = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    fsqId: "FSQNOV9826",
    userEmail: "aarav@example.com",
    method: "UPI",
    amountInr: 301,
    upiId: "aarav@okhdfcbank",
    status: "IN_PROCESS",
    voucherCode: "",
    voucherExpiryDate: "",
    voucherPin: "",
    utrNumber: "",
    adminNote: "",
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("app_config").doc("billing").get());
  await assertFails(unauthDb.collection("app_pages").doc("about").get());
  await assertFails(unauthDb.collection("subscriptions").doc("FSQSUB_1").get());
  await assertFails(unauthDb.collection("withdrawals").doc("wd_1").get());
});

test("User cannot self-escalate isAdFree, planTier, wallet, or isBlocked; Admin can manage all", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "meetfreeblog@gmail.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validAccountPayload(ALICE_UID))
  );

  // Alice cannot self-escalate
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdFree: true,
      planTier: "PRO",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      walletAvailableInr: 5000,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isBlocked: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice can update safe 7-day streak fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      streakCount: 7,
      streakLastOpenDay: "2026-11-28",
      streakStatus: "COMPLETED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin can list users, grant free subscription, and block/unblock
  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      isAdFree: true,
      planTier: "PRO",
      subscriptionExpiresAtMs: Date.now() + 7 * 86400000,
      subscriptionCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Subscriptions enforce PENDING on user create, allow Razorpay paymentId attach, and Admin activation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "meetfreeblog@gmail.com",
    email_verified: true,
  }).firestore();

  // User cannot forge ACTIVE subscription directly
  await assertFails(
    aliceDb.collection("subscriptions").doc("FSQSUB_FORGE").set({
      ...validSubscriptionPayload(ALICE_UID, "FSQSUB_FORGE"),
      status: "ACTIVE",
    })
  );

  // User can create PENDING subscription
  await assertSucceeds(
    aliceDb.collection("subscriptions").doc("FSQSUB_1001").set(
      validSubscriptionPayload(ALICE_UID, "FSQSUB_1001")
    )
  );

  // User can attach razorpayPaymentId while still PENDING
  await assertSucceeds(
    aliceDb.collection("subscriptions").doc("FSQSUB_1001").update({
      razorpayPaymentId: "pay_Test12345",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot read Alice's subscription
  await assertFails(bobDb.collection("subscriptions").doc("FSQSUB_1001").get());

  // User can also create a PENDING order and mark it CANCELLED/FAILED when checkout is dismissed
  await assertSucceeds(
    aliceDb.collection("subscriptions").doc("FSQSUB_CANCEL").set(
      validSubscriptionPayload(ALICE_UID, "FSQSUB_CANCEL")
    )
  );
  await assertSucceeds(
    aliceDb.collection("subscriptions").doc("FSQSUB_CANCEL").update({
      status: "CANCELLED",
      failureReason: "Payment cancelled by user",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Admin can activate confirmed subscription
  await assertSucceeds(
    adminDb.collection("subscriptions").doc("FSQSUB_1001").update({
      status: "ACTIVE",
      startsAtMs: Date.now() - 1000,
      expiresAtMs: Date.now() + 30 * 86400000,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Referral codes, referral attribution, and 7-day streak updates enforce strict anti-abuse rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("referralCodes").doc("FSQNOV9826").set({
      code: "FSQNOV9826",
      ownerUid: ALICE_UID,
      createdAt: ts,
    })
  );

  // Bob can look up Alice's referral code without listing all codes
  await assertSucceeds(bobDb.collection("referralCodes").doc("FSQNOV9826").get());
  await assertFails(bobDb.collection("referralCodes").get());

  // Self-referral is blocked
  await assertFails(
    aliceDb.collection("referrals").doc(ALICE_UID).set(
      validReferralPayload(ALICE_UID, ALICE_UID, ts)
    )
  );

  // Bob claims Alice's referral code (₹10 both users) with deterministic doc ID == BOB_UID
  await assertSucceeds(
    bobDb.collection("referrals").doc(BOB_UID).set(
      validReferralPayload(ALICE_UID, BOB_UID, ts)
    )
  );

  // Bob can advance his streakDays up to 7, cannot tamper with subscriptionCommissionInr or self-credit bonus
  await assertSucceeds(
    bobDb.collection("referrals").doc(BOB_UID).update({
      streakDays: 7,
      streakStatus: "COMPLETED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("referrals").doc(BOB_UID).update({
      signupBonusStatus: "CREDITED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("referrals").doc(BOB_UID).update({
      subscriptionCommissionInr: 159,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice (referrer) can read her referral record
  await assertSucceeds(aliceDb.collection("referrals").doc(BOB_UID).get());
});

test("Withdrawals enforce ₹51 voucher minimum, ₹301 UPI/Bank minimum, and Admin-only fulfillment", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "meetfreeblog@gmail.com",
    email_verified: true,
  }).firestore();

  // Below ₹51 voucher rejected
  await assertFails(
    aliceDb.collection("withdrawals").doc("wd_low_voucher").set({
      ...validVoucherWithdrawal(ALICE_UID),
      amountInr: 50,
    })
  );

  // Below ₹301 UPI rejected
  await assertFails(
    aliceDb.collection("withdrawals").doc("wd_low_upi").set({
      ...validBankWithdrawal(ALICE_UID),
      amountInr: 300,
    })
  );

  // Valid ₹51 voucher & ₹301 UPI requests succeed
  await assertSucceeds(
    aliceDb.collection("withdrawals").doc("wd_v1").set(validVoucherWithdrawal(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("withdrawals").doc("wd_u1").set(validBankWithdrawal(ALICE_UID))
  );

  // User cannot self-approve withdrawal
  await assertFails(
    aliceDb.collection("withdrawals").doc("wd_v1").update({
      status: "SUCCESSFUL",
      voucherCode: "FAKE-1234",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Admin approves with Voucher Code & UTR
  await assertSucceeds(
    adminDb.collection("withdrawals").doc("wd_v1").update({
      status: "SUCCESSFUL",
      voucherCode: "AMZN-9988-7766",
      voucherExpiryDate: "2027-12-31",
      voucherPin: "4421",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertSucceeds(
    adminDb.collection("withdrawals").doc("wd_u1").update({
      status: "SUCCESSFUL",
      utrNumber: "UTR411298765432",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Notifications, billing config, and legal pages are Admin-writeable and authenticated-readable", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "meetfreeblog@gmail.com",
    email_verified: true,
  }).firestore();
  const ts = new Date(Date.now() - 1000);

  // Admin updates Update 1.0 billing & ads-heavy monetization config
  await assertSucceeds(
    adminDb.collection("app_config").doc("billing").set({
      gstPercent: 18,
      processingFeeInr: 5,
      razorpayMode: "TEST",
      razorpayKeyId: "rzp_test_sample123",
      supportEmail: "support@minesaf.in",
      officialShareUrl: "https://minesaf.in/fasynq",
      signupBonusInr: 10,
      commission30dInr: 39,
      commission3mInr: 99,
      commission1yInr: 159,
      minVoucherInr: 51,
      minBankUpiInr: 301,
      minUsageDaysForWithdrawal: 15,
      subscriptionEnabled: false,
      adsEnabled: true,
      appOpenAdsEnabled: true,
      rewardedAdsEnabled: true,
      bannerAdsEnabled: true,
      interstitialAdsEnabled: true,
      nativeAdsEnabled: true,
      adDensityMode: "HIGH",
      admobBannerId: "ca-app-pub-6456074893794695/1111111111",
      admobInterstitialId: "ca-app-pub-6456074893794695/2222222222",
      admobNativeId: "ca-app-pub-6456074893794695/3333333333",
      interstitialFrequencyClicks: 2,
      interstitialCooldownSec: 45,
      plans: [],
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("app_pages").doc("privacy_policy").set({
      pageId: "privacy_policy",
      title: "Privacy Policy",
      content: "Fasynq processes your PDFs and images locally on device.",
      updatedAt: ts,
    })
  );

  // Alice can read config & pages, cannot edit
  await assertSucceeds(aliceDb.collection("app_config").doc("billing").get());
  await assertSucceeds(aliceDb.collection("app_pages").doc("privacy_policy").get());
  await assertFails(
    aliceDb.collection("app_pages").doc("privacy_policy").update({
      content: "Defaced",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Specific notification readable only by recipient & Admin
  await assertSucceeds(
    adminDb.collection("notifications").doc("notif_1").set({
      title: "Subscription Active",
      body: "Your 30 Days plan is now active.",
      audience: "SPECIFIC",
      targetUserId: ALICE_UID,
      targetFsqId: "FSQNOV9826",
      createdByUid: ADMIN_UID,
      createdAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("notifications").doc("notif_1").get());
  await assertFails(bobDb.collection("notifications").doc("notif_1").get());
});

test("Client/frontend collections cannot store Razorpay secrets (default-deny enforced)", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "meetfreeblog@gmail.com",
    email_verified: true,
  }).firestore();
  const ts = new Date(Date.now() - 1000);

  await assertFails(
    adminDb.collection("admin_secrets").doc("razorpay").set({
      razorpayKeySecret: "must_never_be_client_stored",
      updatedAt: ts,
    })
  );
  await assertFails(aliceDb.collection("admin_secrets").doc("razorpay").get());
  await assertFails(unauthDb.collection("admin_secrets").doc("razorpay").get());
});

