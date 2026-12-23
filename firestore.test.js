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

  // Alice cannot forge a streak jump straight from 0 to 7 or mark COMPLETED on Day 0
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      streakCount: 7,
      streakLastOpenDay: "2026-11-28",
      streakStatus: "COMPLETED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice can advance her daily streak safely by 1 step
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      streakCount: 1,
      streakLastOpenDay: "2026-11-28",
      streakStatus: "IN_PROGRESS",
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

  // User can attach razorpayPaymentId + orderId + signature while still PENDING
  await assertSucceeds(
    aliceDb.collection("subscriptions").doc("FSQSUB_1001").update({
      razorpayPaymentId: "pay_Test12345",
      razorpayOrderId: "order_Test12345",
      razorpaySignature: "9c8b7a6f5e4d3c2b1a0987654321fedcba",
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

  // User can also create a real app FSQSUB-20261204-XXXXXX order, attach pay_U80aOei8wshqAM, and immediately activate Pro on users/{uid}
  const realSubId = "FSQSUB-20261204-K9M2P4";
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validAccountPayload(ALICE_UID))
  );

  // Mod APK cannot activate Pro on users/{uid} if the referenced subscription doc does not exist or is still PENDING
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdFree: true,
      planTier: "PRO",
      subscriptionExpiresAtMs: Date.now() + 7 * 86400000,
      activeSubscriptionId: realSubId,
      activePlanId: "plan_7d",
      activePlanName: "7 Days Pass",
      subscriptionCount: 1,
      updatedAt: new Date(),
    })
  );

  await assertSucceeds(
    aliceDb.collection("subscriptions").doc(realSubId).set(
      validSubscriptionPayload(ALICE_UID, realSubId)
    )
  );
  await assertSucceeds(
    aliceDb.collection("subscriptions").doc(realSubId).update({
      razorpayPaymentId: "pay_U80aOei8wshqAM",
      status: "ACTIVE",
      startsAtMs: Date.now(),
      expiresAtMs: Date.now() + 7 * 86400000,
      failureReason: "",
      updatedAt: new Date(),
    })
  );

  // Once a subscription is ACTIVE, a non-admin client/mod-APK cannot tamper with its expiresAtMs or status again
  await assertFails(
    aliceDb.collection("subscriptions").doc(realSubId).update({
      razorpayPaymentId: "pay_U80aOei8wshqAM",
      status: "ACTIVE",
      startsAtMs: Date.now(),
      expiresAtMs: Date.now() + 365 * 86400000,
      failureReason: "",
      updatedAt: new Date(),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdFree: true,
      planTier: "PRO",
      subscriptionExpiresAtMs: Date.now() + 7 * 86400000,
      activeSubscriptionId: realSubId,
      activePlanId: "plan_7d",
      activePlanName: "7 Days Pass",
      subscriptionCount: 1,
      updatedAt: new Date(),
    })
  );

  // Admin can gift a ₹0 free subscription plan directly
  await assertSucceeds(
    adminDb.collection("subscriptions").doc("FSQSUB-ADM-998877").set({
      ...validSubscriptionPayload(ALICE_UID, "FSQSUB-ADM-998877"),
      baseAmountInr: 0,
      gstAmountInr: 0,
      totalPayableInr: 0,
      paymentMode: "ADMIN_GRANT",
      status: "ACTIVE",
      giftedByAdmin: true,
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
    aliceDb.collection("users").doc(ALICE_UID).set(validAccountPayload(ALICE_UID))
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set(validAccountPayload(BOB_UID))
  );

  // Before Bob claims Alice's referral code, Bob cannot credit Alice's wallet
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      walletAvailableInr: 50,
      updatedAt: new Date(),
    })
  );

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

  // Bob claims Alice's referral code with deterministic doc ID == BOB_UID
  await assertSucceeds(
    bobDb.collection("referrals").doc(BOB_UID).set(
      validReferralPayload(ALICE_UID, BOB_UID, ts)
    )
  );

  // Now that Bob is linked to Alice in /referrals/{BOB_UID}, Bob can credit a valid commission (<= 1500 INR) to Alice's wallet, but cannot credit a fake huge amount (e.g. 5000 INR)
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      walletAvailableInr: 5000,
      updatedAt: new Date(),
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).update({
      walletAvailableInr: 35,
      updatedAt: new Date(),
    })
  );

  // Bob cannot jump straight from streakDays=1 to 7 or forge COMPLETED prematurely
  await assertFails(
    bobDb.collection("referrals").doc(BOB_UID).update({
      streakDays: 7,
      streakStatus: "COMPLETED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob can advance his consecutive daily streak by +1 day
  await assertSucceeds(
    bobDb.collection("referrals").doc(BOB_UID).update({
      streakDays: 2,
      streakStatus: "IN_PROGRESS",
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

test("Withdrawals enforce ₹51 voucher minimum, ₹100 UPI/Bank minimum, and Admin-only fulfillment", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "meetfreeblog@gmail.com",
    email_verified: true,
  }).firestore();

  // Seed Alice's profile and Admin-approved ₹400 available wallet balance
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validAccountPayload(ALICE_UID))
  );
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      walletAvailableInr: 400,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Withdrawal exceeding available wallet balance (₹401 > ₹400) is blocked server-side
  await assertFails(
    aliceDb.collection("withdrawals").doc("wd_overdraft").set({
      ...validBankWithdrawal(ALICE_UID),
      amountInr: 401,
    })
  );

  // Below ₹51 voucher rejected
  await assertFails(
    aliceDb.collection("withdrawals").doc("wd_low_voucher").set({
      ...validVoucherWithdrawal(ALICE_UID),
      amountInr: 50,
    })
  );

  // Below ₹100 UPI rejected
  await assertFails(
    aliceDb.collection("withdrawals").doc("wd_low_upi").set({
      ...validBankWithdrawal(ALICE_UID),
      amountInr: 99,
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

  // Admin cannot leak razorpayKeySecret inside public app_config/billing
  await assertFails(
    adminDb.collection("app_config").doc("billing").set({
      gstPercent: 18,
      processingFeeInr: 0,
      razorpayMode: "TEST",
      razorpayKeyId: "rzp_test_sample123456",
      razorpayKeySecret: "leaked_secret_must_fail",
      updatedAt: ts,
    })
  );

  // Admin updates Update 1.0 billing & ads-heavy monetization config safely
  await assertSucceeds(
    adminDb.collection("app_config").doc("billing").set({
      gstPercent: 18,
      processingFeeInr: 5,
      razorpayMode: "TEST",
      razorpayKeyId: "rzp_test_sample123456",
      razorpaySecretConfigured: true,
      razorpayBackendUrl: "https://us-central1-fasynq.cloudfunctions.net/razorpayApi",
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

  // Targeted & scheduled campaign (EXPIRING_PRO / TOP_REFERRERS with scheduledAtMs & campaignTag)
  await assertSucceeds(
    adminDb.collection("notifications").doc("notif_campaign_1").set({
      title: "Renew Before Expiry",
      body: "Use code SAVE20 for 20% off your next Pro renewal.",
      audience: "EXPIRING_PRO",
      targetUserId: "",
      targetFsqId: "",
      scheduledAtMs: Date.now() + 3600000,
      campaignTag: "renewal_save20",
      createdByUid: ADMIN_UID,
      createdAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("notifications").doc("notif_campaign_1").get());
});

test("Admin Vault protects Razorpay Secret Key with zero client/user access", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "meetfreeblog@gmail.com",
    email_verified: true,
  }).firestore();
  const ts = new Date(Date.now() - 1000);

  // Admin stores Razorpay Key Secret securely inside admin_vault/razorpay
  await assertSucceeds(
    adminDb.collection("admin_vault").doc("razorpay").set({
      razorpayMode: "TEST",
      razorpayKeyId: "rzp_test_AbCdEf12345678",
      razorpayKeySecret: "SecretKey9876543210XyZ",
      razorpayBackendUrl: "",
      updatedAt: ts,
    })
  );
  await assertSucceeds(adminDb.collection("admin_vault").doc("razorpay").get());

  // Regular users & unauthenticated clients CANNOT read or write admin_vault
  await assertFails(aliceDb.collection("admin_vault").doc("razorpay").get());
  await assertFails(unauthDb.collection("admin_vault").doc("razorpay").get());
  await assertFails(
    aliceDb.collection("admin_vault").doc("razorpay").set({
      razorpayMode: "TEST",
      razorpayKeyId: "rzp_test_Hack1234567890",
      razorpayKeySecret: "hacked_secret",
      updatedAt: ts,
    })
  );

  // Arbitrary unknown collections remain default-denied
  await assertFails(
    adminDb.collection("admin_secrets").doc("razorpay").set({
      razorpayKeySecret: "must_never_be_client_stored",
      updatedAt: ts,
    })
  );

  // User activity stream: owners can log payment lifecycle events, cannot spoof others or read admin stream
  await assertSucceeds(
    aliceDb.collection("user_activity").doc("act_1").set({
      userId: ALICE_UID,
      fsqId: "FSQNOV9826",
      userEmail: "aarav@example.com",
      actionType: "PAYMENT_CAPTURED",
      details: "Captured pay_Test12345 for 30 Days Pro",
      createdAt: ts,
    })
  );
  await assertFails(aliceDb.collection("user_activity").get());
  await assertSucceeds(adminDb.collection("user_activity").get());
});

test("Store kill-switch, catalog, promo redemptions, paid unlocks, and issue reports enforce zero-trust rules", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "meetfreeblog@gmail.com",
    email_verified: true,
  }).firestore();
  const ts = new Date(Date.now() - 1000);

  // 1. Admin toggles storeEnabled & subscriptionEnabled on app_config/billing
  await assertSucceeds(
    adminDb.collection("app_config").doc("billing").set({
      storeEnabled: true,
      subscriptionEnabled: true,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("app_config").doc("billing").update({
      storeEnabled: false,
      updatedAt: ts,
    })
  );

  // 2. Admin creates Shopping category & Store items (Paid E-book + Free Course)
  await assertSucceeds(
    adminDb.collection("store_categories").doc("cat_beauty").set({
      categoryId: "cat_beauty",
      name: "Beauty",
      slug: "beauty",
      iconKey: "sparkles",
      sortOrder: 1,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("store_categories").doc("cat_hack").set({
      categoryId: "cat_hack",
      name: "Hack",
      active: true,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    adminDb.collection("store_items").doc("ebook_1").set({
      itemId: "ebook_1",
      itemType: "EBOOK",
      title: "Mastering Modern Android",
      category: "Tech",
      description: "Comprehensive guide",
      keywords: ["android", "kotlin"],
      thumbnailUrl: "https://minesaf.in/cover.jpg",
      priceInr: 500,
      mrpInr: 799,
      isFree: false,
      active: true,
      featured: true,
      clickCount: 0,
      deliveryMode: "IN_APP_READ_ONLY",
      readerContent: "Chapter 1: Getting Started...",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("store_items").doc("course_free_1").set({
      itemId: "course_free_1",
      itemType: "COURSE",
      title: "Free Productivity Crash Course",
      category: "Productivity",
      description: "Free starter course",
      keywords: ["productivity"],
      thumbnailUrl: "https://minesaf.in/course.jpg",
      priceInr: 0,
      isFree: true,
      active: true,
      featured: false,
      clickCount: 0,
      videoUrl: "https://minesaf.in/demo.mp4",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Signed-in user can read catalog & increment clickCount by +1 only; unauth cannot read
  await assertFails(unauthDb.collection("store_items").doc("ebook_1").get());
  await assertSucceeds(aliceDb.collection("store_items").doc("ebook_1").get());
  await assertSucceeds(
    aliceDb.collection("store_items").doc("ebook_1").update({
      clickCount: 1,
      updatedAt: ts,
    })
  );
  // User cannot change price or tamper with clickCount by +10
  await assertFails(
    aliceDb.collection("store_items").doc("ebook_1").update({
      priceInr: 0,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("store_items").doc("ebook_1").update({
      clickCount: 11,
      updatedAt: ts,
    })
  );

  // 3. Promo code creation (Admin only) & controlled redemption counter
  await assertSucceeds(
    adminDb.collection("store_promos").doc("promo_save10").set({
      promoId: "promo_save10",
      code: "SAVE10",
      label: "10% Off Orders Rs.500+",
      discountType: "PERCENT",
      discountValue: 10,
      minCartInr: 500,
      scope: "ALL",
      targetUserId: "",
      targetFsqId: "",
      targetEmail: "",
      maxTotalUses: 2,
      maxUsesPerUser: 1,
      usedCount: 0,
      expiresAtMs: Date.now() + 86400000,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("store_promos").doc("promo_save10").update({
      usedCount: 1,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("store_promos").doc("promo_save10").update({
      discountValue: 100,
      updatedAt: ts,
    })
  );

  // 4. Paid unlock cannot be forged before a valid PAID_UNLOCKED order
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("storeLibrary").doc("ebook_1").set({
      itemId: "ebook_1",
      itemType: "EBOOK",
      title: "Mastering Modern Android",
      orderId: "FSQORD_FAKE",
      unlockedBy: "PAYMENT",
      lastReadPage: 0,
      lastReadProgress: 0,
      unlockedAt: ts,
      updatedAt: ts,
    })
  );
  // Paid order cannot be created directly as PAID_UNLOCKED without pay_... ID
  await assertFails(
    aliceDb.collection("store_orders").doc("FSQORD_FORGE").set({
      orderId: "FSQORD_FORGE",
      userId: ALICE_UID,
      fsqId: "FSQNOV9826",
      userName: "Aarav",
      userEmail: "aarav@example.com",
      items: [{ itemId: "ebook_1", title: "Mastering Modern Android", itemType: "EBOOK", priceInr: 500 }],
      itemIds: ["ebook_1"],
      subtotalInr: 500,
      promoCode: "SAVE10",
      discountInr: 50,
      finalPaidInr: 450,
      currency: "INR",
      paymentMode: "TEST",
      razorpayPaymentId: "",
      status: "PAID_UNLOCKED",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid PENDING -> PAID_UNLOCKED with Razorpay pay_... ID -> unlocks library cleanly
  await assertSucceeds(
    aliceDb.collection("store_orders").doc("FSQORD_1001").set({
      orderId: "FSQORD_1001",
      userId: ALICE_UID,
      fsqId: "FSQNOV9826",
      userName: "Aarav",
      userEmail: "aarav@example.com",
      items: [{ itemId: "ebook_1", title: "Mastering Modern Android", itemType: "EBOOK", priceInr: 500 }],
      itemIds: ["ebook_1"],
      subtotalInr: 500,
      promoCode: "SAVE10",
      discountInr: 50,
      finalPaidInr: 450,
      currency: "INR",
      paymentMode: "TEST",
      razorpayPaymentId: "",
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("store_orders").doc("FSQORD_1001").update({
      razorpayPaymentId: "pay_LiveStore987654",
      status: "PAID_UNLOCKED",
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("storeLibrary").doc("ebook_1").set({
      itemId: "ebook_1",
      itemType: "EBOOK",
      title: "Mastering Modern Android",
      orderId: "FSQORD_1001",
      unlockedBy: "PAYMENT",
      lastReadPage: 0,
      lastReadProgress: 0,
      unlockedAt: ts,
      updatedAt: ts,
    })
  );
  // Owner can save reader bookmark progress; Bob cannot read Alice's order or library
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("storeLibrary").doc("ebook_1").update({
      lastReadPage: 4,
      lastReadProgress: 0.4,
      updatedAt: ts,
    })
  );
  await assertFails(bobDb.collection("store_orders").doc("FSQORD_1001").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("storeLibrary").doc("ebook_1").get());

  // Free item unlocks directly
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("storeLibrary").doc("course_free_1").set({
      itemId: "course_free_1",
      itemType: "COURSE",
      title: "Free Productivity Crash Course",
      orderId: "",
      unlockedBy: "FREE",
      lastReadPage: 0,
      lastReadProgress: 0,
      unlockedAt: ts,
      updatedAt: ts,
    })
  );

  // 5. Issue reporting (owner creates OPEN, Admin manually unlocks & resolves)
  await assertSucceeds(
    aliceDb.collection("store_issue_reports").doc("rep_1001").set({
      reportId: "rep_1001",
      userId: ALICE_UID,
      fsqId: "FSQNOV9826",
      userName: "Aarav",
      userEmail: "aarav@example.com",
      orderId: "FSQORD_1001",
      paymentId: "pay_LiveStore987654",
      itemIds: ["ebook_1"],
      itemSummary: "Mastering Modern Android",
      orderType: "STORE",
      issueMessage: "Payment succeeded but download did not start automatically.",
      screenshotRef: "",
      status: "OPEN",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(bobDb.collection("store_issue_reports").doc("rep_1001").get());
  await assertSucceeds(
    adminDb.collection("store_issue_reports").doc("rep_1001").update({
      status: "RESOLVED",
      adminNote: "Manually verified and unlocked.",
      resolvedAt: ts,
      updatedAt: ts,
    })
  );
});

test("Chunked E-book PDFs, festival occasion promos, and Admin month-wise order deletion enforce security rules", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "meetfreeblog@gmail.com",
    email_verified: true,
  }).firestore();
  const ts = new Date(Date.now() - 1000);

  // 1. Admin creates In-App PDF E-book with external buttons & uploads chunked PDF segments
  await assertSucceeds(
    adminDb.collection("store_items").doc("ebook_pdf_big").set({
      itemId: "ebook_pdf_big",
      itemType: "EBOOK",
      title: "Illustrated Android Handbook",
      category: "Tech",
      priceInr: 249,
      active: true,
      deliveryMode: "IN_APP_READ_ONLY",
      ebookReaderType: "IN_APP_PDF",
      pdfChunkCount: 2,
      pdfFileName: "handbook.pdf",
      pdfSizeBytes: 3800000,
      protectScreenshots: true,
      externalButtons: [
        { label: "Buy on Amazon", platform: "Amazon", url: "https://amazon.in/dp/B0001" },
        { label: "Read More", platform: "Website", url: "https://minesaf.in/handbook" },
      ],
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("store_items").doc("ebook_pdf_big").collection("fileChunks").doc("chunk_0").set({
      chunkIndex: 0,
      totalChunks: 2,
      data: "JVBERi0xLjQK...",
      mimeType: "application/pdf",
      fileName: "handbook.pdf",
      updatedAt: ts,
    })
  );
  // Signed-in user can read PDF chunks; unauth cannot; non-admin cannot write or delete chunks
  await assertSucceeds(aliceDb.collection("store_items").doc("ebook_pdf_big").collection("fileChunks").doc("chunk_0").get());
  await assertFails(unauthDb.collection("store_items").doc("ebook_pdf_big").collection("fileChunks").doc("chunk_0").get());
  await assertFails(
    aliceDb.collection("store_items").doc("ebook_pdf_big").collection("fileChunks").doc("chunk_1").set({
      chunkIndex: 1,
      data: "FAKE",
      updatedAt: ts,
    })
  );
  await assertFails(aliceDb.collection("store_items").doc("ebook_pdf_big").collection("fileChunks").doc("chunk_0").delete());

  // 2. Festival-themed promo with SUBSCRIPTION scope
  await assertSucceeds(
    adminDb.collection("store_promos").doc("promo_diwali25").set({
      promoId: "promo_diwali25",
      code: "DIWALI25",
      label: "Diwali Mega Offer",
      discountType: "PERCENT",
      discountValue: 25,
      minCartInr: 100,
      scope: "SUBSCRIPTION",
      occasionTheme: "DIWALI",
      maxTotalUses: 500,
      maxUsesPerUser: 1,
      usedCount: 0,
      active: true,
      updatedAt: ts,
    })
  );

  // 3. Admin month-wise deletion on store_orders & subscriptions (users cannot delete store_orders or active subscriptions)
  await assertSucceeds(
    aliceDb.collection("store_orders").doc("FSQORD_DEL_1").set({
      orderId: "FSQORD_DEL_1",
      userId: ALICE_UID,
      fsqId: "FSQNOV9826",
      userEmail: "aarav@example.com",
      items: [{ itemId: "ebook_pdf_big", title: "Illustrated Android Handbook", itemType: "EBOOK", priceInr: 249 }],
      itemIds: ["ebook_pdf_big"],
      subtotalInr: 249,
      discountInr: 0,
      finalPaidInr: 249,
      currency: "INR",
      paymentMode: "TEST",
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("subscriptions").doc("FSQSUB_DEL_1").set({
      ...validSubscriptionPayload(ALICE_UID, "FSQSUB_DEL_1", ts),
      status: "ACTIVE",
      startsAtMs: Date.now() - 1000,
      expiresAtMs: Date.now() + 30 * 86400000,
    })
  );
  await assertFails(aliceDb.collection("store_orders").doc("FSQORD_DEL_1").delete());
  await assertFails(aliceDb.collection("subscriptions").doc("FSQSUB_DEL_1").delete());
  await assertSucceeds(adminDb.collection("store_orders").doc("FSQORD_DEL_1").delete());
  await assertSucceeds(adminDb.collection("subscriptions").doc("FSQSUB_DEL_1").delete());
  await assertSucceeds(adminDb.collection("store_items").doc("ebook_pdf_big").collection("fileChunks").doc("chunk_0").delete());
});

test("Shopping marketRating, atomic traffic/redirect analytics, and E-book/Course reviews with silent Admin moderation enforce zero-trust rules", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "meetfreeblog@gmail.com",
    email_verified: true,
  }).firestore();
  const ts = new Date(Date.now() - 2000);

  // 1. Shopping product with invalid marketRating (> 5) is rejected; valid 4.6 succeeds
  await assertFails(
    adminDb.collection("store_items").doc("shop_invalid_rating").set({
      itemId: "shop_invalid_rating",
      itemType: "SHOPPING",
      title: "Invalid Rating Gadget",
      category: "Electronics",
      priceInr: 999,
      active: true,
      marketRating: 5.5,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("store_items").doc("shop_1").set({
      itemId: "shop_1",
      itemType: "SHOPPING",
      title: "Wireless Earbuds Pro",
      category: "Electronics",
      priceInr: 1299,
      mrpInr: 2999,
      active: true,
      marketRating: 4.6,
      clickCount: 0,
      detailViewCount: 0,
      buttonClickCount: 0,
      redirectCount: 0,
      updatedAt: ts,
    })
  );

  // Signed-in user can atomically increment detailViewCount, buttonClickCount, redirectCount, clickCount by +1
  await assertSucceeds(
    aliceDb.collection("store_items").doc("shop_1").update({
      detailViewCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("store_items").doc("shop_1").update({
      clickCount: 1,
      buttonClickCount: 1,
      redirectCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Signed-in user cannot jump analytics counters by +5 or alter marketRating
  await assertFails(
    aliceDb.collection("store_items").doc("shop_1").update({
      detailViewCount: 6,
      updatedAt: new Date(),
    })
  );
  await assertFails(
    aliceDb.collection("store_items").doc("shop_1").update({
      marketRating: 1.0,
      updatedAt: new Date(),
    })
  );

  // 2. Seed an E-book and unlock it for Alice ONLY (Bob has NOT purchased it)
  await assertSucceeds(
    adminDb.collection("store_items").doc("ebook_rev_1").set({
      itemId: "ebook_rev_1",
      itemType: "EBOOK",
      title: "Clean Architecture Guide",
      category: "Tech",
      priceInr: 199,
      isFree: true,
      active: true,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("storeLibrary").doc("ebook_rev_1").set({
      itemId: "ebook_rev_1",
      itemType: "EBOOK",
      title: "Clean Architecture Guide",
      orderId: "",
      unlockedBy: "FREE",
      lastReadPage: 0,
      lastReadProgress: 0,
      unlockedAt: ts,
      updatedAt: ts,
    })
  );

  const reviewId = `ebook_rev_1__${ALICE_UID}`;
  const validReview = {
    reviewId,
    itemId: "ebook_rev_1",
    itemType: "EBOOK",
    itemTitle: "Clean Architecture Guide",
    userId: ALICE_UID,
    fsqId: "FSQNOV9826",
    userName: "Aarav Sharma",
    userEmail: "aarav@example.com",
    rating: 4,
    comment: "Clear chapters and practical code examples.",
    createdAt: ts,
    updatedAt: ts,
  };

  // Unpurchased user (Bob) cannot review ebook_rev_1
  await assertFails(
    bobDb.collection("store_reviews").doc(`ebook_rev_1__${BOB_UID}`).set({
      ...validReview,
      reviewId: `ebook_rev_1__${BOB_UID}`,
      userId: BOB_UID,
    })
  );
  // Reviews on SHOPPING products are strictly forbidden
  await assertFails(
    aliceDb.collection("store_reviews").doc(`shop_1__${ALICE_UID}`).set({
      ...validReview,
      reviewId: `shop_1__${ALICE_UID}`,
      itemId: "shop_1",
      itemType: "SHOPPING",
      itemTitle: "Wireless Earbuds Pro",
    })
  );
  // Purchased user (Alice) creates review with deterministic ID
  await assertSucceeds(
    aliceDb.collection("store_reviews").doc(reviewId).set(validReview)
  );
  // Authenticated users can read reviews; unauthenticated cannot
  await assertSucceeds(bobDb.collection("store_reviews").doc(reviewId).get());
  await assertFails(unauthDb.collection("store_reviews").doc(reviewId).get());

  // Owner can update own rating/comment while preserving createdAt
  await assertSucceeds(
    aliceDb.collection("store_reviews").doc(reviewId).update({
      rating: 5,
      comment: "Updated after finishing the final chapter — very useful.",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Cross-user (Bob) cannot edit or delete Alice's review
  await assertFails(
    bobDb.collection("store_reviews").doc(reviewId).update({
      rating: 1,
      comment: "Spam hijack",
      updatedAt: new Date(),
    })
  );
  await assertFails(bobDb.collection("store_reviews").doc(reviewId).delete());

  // Admin can silently edit rating & comment without modifying createdAt, and can delete
  await assertSucceeds(
    adminDb.collection("store_reviews").doc(reviewId).update({
      rating: 5,
      comment: "Practical guide with clean Android architecture tips.",
    })
  );
  await assertSucceeds(adminDb.collection("store_reviews").doc(reviewId).delete());
});

test("Custom discountPercent (1-99), review likes + Admin count control, and Shopping comments moderation/blocking", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "meetfreeblog@gmail.com",
    email_verified: true,
  }).firestore();
  const ts = new Date(Date.now() - 2000);

  // Seed user profiles for Alice & Bob
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validAccountPayload(ALICE_UID)));
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).set(validAccountPayload(BOB_UID)));

  // Non-admin cannot set isCommentBlocked on their own profile
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isCommentBlocked: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // 1. Custom discountPercent (0..99) validation on store_items
  await assertFails(
    adminDb.collection("store_items").doc("shop_bad_disc").set({
      itemId: "shop_bad_disc",
      itemType: "SHOPPING",
      title: "Bad Discount Product",
      category: "Electronics",
      priceInr: 199,
      mrpInr: 999,
      discountPercent: 100,
      active: true,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("store_items").doc("shop_disc_1").set({
      itemId: "shop_disc_1",
      itemType: "SHOPPING",
      title: "Financial Investment Guide Bundle",
      category: "Books & Guides",
      priceInr: 170,
      mrpInr: 1999,
      discountPercent: 85,
      marketRating: 4.6,
      active: true,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("store_items").doc("ebook_like_1").set({
      itemId: "ebook_like_1",
      itemType: "EBOOK",
      title: "Personal Finance Guide",
      category: "Business & Finance",
      priceInr: 149,
      mrpInr: 799,
      discountPercent: 80,
      isFree: true,
      active: true,
      updatedAt: ts,
    })
  );

  // 2. Review likes: Alice buys & reviews ebook_like_1; Bob likes/unlikes; Admin increases/decreases likeCount
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("storeLibrary").doc("ebook_like_1").set({
      itemId: "ebook_like_1",
      itemType: "EBOOK",
      title: "Personal Finance Guide",
      orderId: "",
      unlockedBy: "FREE",
      lastReadPage: 0,
      lastReadProgress: 0,
      unlockedAt: ts,
      updatedAt: ts,
    })
  );
  const revId = `ebook_like_1__${ALICE_UID}`;
  await assertSucceeds(
    aliceDb.collection("store_reviews").doc(revId).set({
      reviewId: revId,
      itemId: "ebook_like_1",
      itemType: "EBOOK",
      itemTitle: "Personal Finance Guide",
      userId: ALICE_UID,
      fsqId: "FSQNOV9826",
      userName: "Aarav Sharma",
      userEmail: "aarav@example.com",
      rating: 5,
      comment: "Practical wealth building guide.",
      likeCount: 0,
      likedByUids: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob likes Alice's review (+1)
  await assertSucceeds(
    bobDb.collection("store_reviews").doc(revId).update({
      likeCount: 1,
      likedByUids: [BOB_UID],
    })
  );
  // Bob cannot spoof +5 likes or inject another UID
  await assertFails(
    bobDb.collection("store_reviews").doc(revId).update({
      likeCount: 6,
      likedByUids: [BOB_UID, "fake_uid"],
    })
  );
  // Bob unlikes Alice's review (-1)
  await assertSucceeds(
    bobDb.collection("store_reviews").doc(revId).update({
      likeCount: 0,
      likedByUids: [],
    })
  );
  // Alice editing her own review cannot spoof likeCount
  await assertFails(
    aliceDb.collection("store_reviews").doc(revId).update({
      rating: 5,
      comment: "Trying to boost my own likes",
      likeCount: 99,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Admin can silently increase & decrease likeCount alongside rating/comment
  await assertSucceeds(
    adminDb.collection("store_reviews").doc(revId).update({
      rating: 5,
      comment: "Practical wealth building guide.",
      likeCount: 42,
    })
  );
  await assertSucceeds(
    adminDb.collection("store_reviews").doc(revId).update({
      likeCount: 18,
    })
  );

  // 3. Shopping product comments: create, pin/unpin, comment-block enforcement, delete
  const cmtPayload = (id, uid, itemId = "shop_disc_1", pinned = false) => ({
    commentId: id,
    itemId,
    itemTitle: "Financial Investment Guide Bundle",
    userId: uid,
    fsqId: "FSQNOV9826",
    userName: "Aarav Sharma",
    comment: "Flipkart price is the lowest right now!",
    isPinned: pinned,
    pinnedAtMs: 0,
    createdAt: ts,
    updatedAt: ts,
  });

  // Unauthenticated cannot read or post comments
  await assertFails(unauthDb.collection("store_comments").doc("cmt_1").get());
  // Cannot post comment on non-SHOPPING item (E-book)
  await assertFails(
    aliceDb.collection("store_comments").doc("cmt_ebook").set(cmtPayload("cmt_ebook", ALICE_UID, "ebook_like_1"))
  );
  // Non-admin cannot create a pre-pinned comment
  await assertFails(
    aliceDb.collection("store_comments").doc("cmt_pin_forged").set(cmtPayload("cmt_pin_forged", ALICE_UID, "shop_disc_1", true))
  );
  // Alice posts valid Shopping comment
  await assertSucceeds(
    aliceDb.collection("store_comments").doc("cmt_1").set(cmtPayload("cmt_1", ALICE_UID))
  );
  // Bob can read Alice's comment, cannot pin or delete it
  await assertSucceeds(bobDb.collection("store_comments").doc("cmt_1").get());
  await assertFails(
    bobDb.collection("store_comments").doc("cmt_1").update({
      isPinned: true,
      pinnedAtMs: Date.now(),
      updatedAt: new Date(),
    })
  );
  await assertFails(bobDb.collection("store_comments").doc("cmt_1").delete());

  // Admin pins and unpins the comment
  await assertSucceeds(
    adminDb.collection("store_comments").doc("cmt_1").update({
      isPinned: true,
      pinnedAtMs: Date.now(),
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    adminDb.collection("store_comments").doc("cmt_1").update({
      isPinned: false,
      pinnedAtMs: 0,
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Admin blocks Alice from commenting across all Shopping products
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      isCommentBlocked: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  // Blocked Alice is denied posting a new comment
  await assertFails(
    aliceDb.collection("store_comments").doc("cmt_blocked").set(cmtPayload("cmt_blocked", ALICE_UID))
  );
  // Bob (not blocked) can still post a comment
  await assertSucceeds(
    bobDb.collection("store_comments").doc("cmt_bob").set({
      ...cmtPayload("cmt_bob", BOB_UID),
      userName: "Rohan Verma",
    })
  );
  // Admin unblocks Alice -> Alice can post again
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      isCommentBlocked: false,
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertSucceeds(
    aliceDb.collection("store_comments").doc("cmt_2").set(cmtPayload("cmt_2", ALICE_UID))
  );

  // Owner can delete own comment; Admin can delete any comment
  await assertSucceeds(aliceDb.collection("store_comments").doc("cmt_2").delete());
  await assertSucceeds(adminDb.collection("store_comments").doc("cmt_1").delete());
  await assertSucceeds(adminDb.collection("store_comments").doc("cmt_bob").delete());
});

test("Large chunked PDFs (25+ MB / chunkIndex up to 120) and optional E-book audioChunks enforce zero-trust rules", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "meetfreeblog@gmail.com",
    email_verified: true,
  }).firestore();
  const ts = new Date(Date.now() - 1000);

  // Admin creates E-book with large PDF + optional chunked audio + enableReadAloud
  await assertSucceeds(
    adminDb.collection("store_items").doc("ebook_large_audio").set({
      itemId: "ebook_large_audio",
      itemType: "EBOOK",
      title: "Complete Finance Encyclopedia",
      category: "Business & Finance",
      priceInr: 299,
      active: true,
      deliveryMode: "DOWNLOADABLE",
      ebookReaderType: "PDF_IN_APP",
      pageCount: 420,
      enableReadAloud: true,
      protectScreenshots: true,
      pdfChunkCount: 45,
      pdfFileName: "finance_encyclopedia.pdf",
      pdfSizeBytes: 22 * 1024 * 1024,
      audioChunkCount: 46,
      audioFileName: "finance_audiobook.mp3",
      audioSizeBytes: 23 * 1024 * 1024,
      audioMimeType: "audio/mpeg",
      updatedAt: ts,
    })
  );

  // Large PDF chunk index 60 succeeds; index 121 is rejected
  await assertSucceeds(
    adminDb.collection("store_items").doc("ebook_large_audio").collection("fileChunks").doc("chunk_60").set({
      chunkIndex: 60,
      totalChunks: 61,
      mimeType: "application/pdf",
      data: "JVBERi0xLjQK...",
      updatedAt: ts,
    })
  );
  await assertFails(
    adminDb.collection("store_items").doc("ebook_large_audio").collection("fileChunks").doc("chunk_121").set({
      chunkIndex: 121,
      totalChunks: 122,
      mimeType: "application/pdf",
      data: "JVBERi0xLjQK...",
      updatedAt: ts,
    })
  );

  // Admin writes optional audioChunks (chunk 0 & chunk 45); chunk 121 fails
  await assertSucceeds(
    adminDb.collection("store_items").doc("ebook_large_audio").collection("audioChunks").doc("chunk_0").set({
      chunkIndex: 0,
      totalChunks: 46,
      mimeType: "audio/mpeg",
      data: "SUQzAwAAAA...",
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("store_items").doc("ebook_large_audio").collection("audioChunks").doc("chunk_45").set({
      chunkIndex: 45,
      totalChunks: 46,
      mimeType: "audio/mpeg",
      data: "SUQzAwAAAA...",
      updatedAt: ts,
    })
  );
  await assertFails(
    adminDb.collection("store_items").doc("ebook_large_audio").collection("audioChunks").doc("chunk_121").set({
      chunkIndex: 121,
      totalChunks: 122,
      mimeType: "audio/mpeg",
      data: "SUQzAwAAAA...",
      updatedAt: ts,
    })
  );

  // Signed-in user can read audioChunks; unauth cannot; non-admin cannot write or delete
  await assertSucceeds(aliceDb.collection("store_items").doc("ebook_large_audio").collection("audioChunks").doc("chunk_0").get());
  await assertFails(unauthDb.collection("store_items").doc("ebook_large_audio").collection("audioChunks").doc("chunk_0").get());
  await assertFails(
    aliceDb.collection("store_items").doc("ebook_large_audio").collection("audioChunks").doc("chunk_1").set({
      chunkIndex: 1,
      totalChunks: 46,
      mimeType: "audio/mpeg",
      data: "HACK",
      updatedAt: ts,
    })
  );
  await assertFails(aliceDb.collection("store_items").doc("ebook_large_audio").collection("audioChunks").doc("chunk_0").delete());

  // Admin can clean up chunks
  await assertSucceeds(adminDb.collection("store_items").doc("ebook_large_audio").collection("audioChunks").doc("chunk_0").delete());
  await assertSucceeds(adminDb.collection("store_items").doc("ebook_large_audio").collection("fileChunks").doc("chunk_60").delete());
});


