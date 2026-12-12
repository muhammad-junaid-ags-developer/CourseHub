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
const ADMIN_UID = "admin_789";
const ADMIN_EMAIL = "junaidallied6@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTimestamp() {
  return new Date(Date.now() - 1000);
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

// --- 1. UNAUTHENTICATED DENIALS ---

test("Unauthenticated user: cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").get());
  await assertFails(unauthDb.collection("courses").get());
  await assertFails(unauthDb.collection("enrollments").get());
  await assertFails(unauthDb.collection("reviews").get());
  await assertFails(unauthDb.collection("promo_codes").doc("WELCOME10").get());
  await assertFails(unauthDb.collection("course_requests").get());
  await assertFails(unauthDb.collection("app_updates").doc("latest").get());
});

// --- 2. USERS PII ISOLATION & ANTI-PRIVILEGE-ESCALATION ---

test("Authenticated user: can create and query own user profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc("alice_user").set({
      authUid: ALICE_UID,
      username: "alice_user",
      passwordHash: "GOOGLE_AUTH_TOKEN",
      userId: "CH-G-10001",
      email: "alice@example.com",
      email_lowercase: "alice@example.com",
      isAdmin: false,
      createdAt: Date.now(),
      isEmailVerified: true,
      isAccountDisabled: false,
      lastReminderAt: 0,
      interests: "AI",
      grindField: "Android",
      experienceLevel: "Beginner",
      hasCompletedOnboarding: true,
      updatedAt: pastTimestamp(),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").where("authUid", "==", ALICE_UID).get()
  );
});

test("Authenticated user: cannot self-assign isAdmin=true or read another user's profile (PII)", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc("bob_user").set({
      authUid: BOB_UID,
      username: "bob_user",
      userId: "CH-G-20002",
      email: "bob@example.com",
      isAdmin: false,
      createdAt: Date.now(),
      updatedAt: pastTimestamp(),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  // Cross-user get & unfiltered list fail
  await assertFails(aliceDb.collection("users").doc("bob_user").get());
  await assertFails(aliceDb.collection("users").get());

  // Privilege escalation fails
  await assertFails(
    aliceDb.collection("users").doc("alice_admin").set({
      authUid: ALICE_UID,
      username: "alice_admin",
      userId: "CH-G-10001",
      email: "alice@example.com",
      isAdmin: true,
      createdAt: Date.now(),
      updatedAt: pastTimestamp(),
    })
  );

  // Shadow update with ghost field fails
  await assertFails(
    aliceDb.collection("users").doc("alice_ghost").set({
      authUid: ALICE_UID,
      username: "alice_ghost",
      userId: "CH-G-10001",
      email: "alice@example.com",
      isAdmin: false,
      createdAt: Date.now(),
      ghostField: "evil",
      updatedAt: pastTimestamp(),
    })
  );
});

test("Admin can schedule 3-day deletion grace period, withdraw it, and permanently delete user; non-admin cannot tamper deletion fields", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc("alice_user").set({
      authUid: ALICE_UID,
      username: "alice_user",
      userId: "CH-G-10001",
      email: "alice@example.com",
      isAdmin: false,
      createdAt: Date.now(),
      updatedAt: pastTimestamp(),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const now = Date.now();
  const graceEnd = now + 3 * 24 * 60 * 60 * 1000;

  // Non-admin cannot modify deletion fields on their own document
  await assertFails(
    aliceDb.collection("users").doc("alice_user").update({
      deletionRequestedAt: 0,
      deletionGraceEndsAt: 0,
      updatedAt: pastTimestamp(),
    })
  );

  // Admin schedules 3-day grace deletion
  await assertSucceeds(
    adminDb.collection("users").doc("alice_user").update({
      deletionRequestedAt: now,
      deletionGraceEndsAt: graceEnd,
      deletionEmailsSentDays: 1,
      lastDeletionEmailSentAt: now,
      updatedAt: pastTimestamp(),
    })
  );

  // Admin withdraws deletion
  await assertSucceeds(
    adminDb.collection("users").doc("alice_user").update({
      deletionRequestedAt: 0,
      deletionGraceEndsAt: 0,
      deletionEmailsSentDays: 0,
      lastDeletionEmailSentAt: 0,
      updatedAt: pastTimestamp(),
    })
  );

  // Admin permanently deletes user
  await assertSucceeds(adminDb.collection("users").doc("alice_user").delete());
});

// --- 3. EMAIL SPOOFING ATTACK TEST ---

test("Email spoofing: unverified admin email is rejected from admin writes", async () => {
  const spoofedDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();

  await assertFails(
    spoofedDb.collection("courses").doc("course_1").set({
      id: "course_1",
      title: "Hacked Course",
      category: "Security",
      price: "PKR 0",
      isActive: true,
      updatedAt: pastTimestamp(),
    })
  );

  await assertFails(spoofedDb.collection("users").get());
});

// --- 4. ADMIN COURSE MANAGEMENT ---

test("Verified admin can create/update/delete courses; non-admin can only read", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    adminDb.collection("courses").doc("course_kotlin").set({
      id: "course_kotlin",
      title: "Kotlin Mastery",
      category: "Android",
      price: "PKR 5,000",
      isActive: true,
      updatedAt: pastTimestamp(),
    })
  );

  await assertSucceeds(aliceDb.collection("courses").get());

  await assertFails(
    aliceDb.collection("courses").doc("course_hacked").set({
      id: "course_hacked",
      title: "Unauthorized",
      category: "Tech",
      price: "PKR 100",
      isActive: true,
      updatedAt: pastTimestamp(),
    })
  );
});

// --- 5. ENROLLMENTS OWNERSHIP & STATUS LOCK ---

test("Enrollments: owner creates Pending, cannot self-approve to Accepted, cannot read Bob's enrollment", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("enrollments").doc("enroll_bob").set({
      authUid: BOB_UID,
      id: 1,
      username: "bob",
      userId: "CH-G-20002",
      userEmail: "bob@example.com",
      courseId: 10,
      courseTitle: "Kotlin Mastery",
      price: "PKR 5,000",
      paymentMethod: "EasyPaisa",
      transactionId: "TID-999",
      enrolledAt: Date.now(),
      status: "Pending",
      receiptImage: "",
      updatedAt: pastTimestamp(),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Cannot create already-Accepted enrollment
  await assertFails(
    aliceDb.collection("enrollments").doc("enroll_alice_bad").set({
      authUid: ALICE_UID,
      username: "alice",
      userId: "CH-G-10001",
      courseTitle: "Kotlin Mastery",
      price: "PKR 5,000",
      paymentMethod: "EasyPaisa",
      enrolledAt: Date.now(),
      status: "Accepted",
      updatedAt: pastTimestamp(),
    })
  );

  // Valid Pending creation succeeds
  await assertSucceeds(
    aliceDb.collection("enrollments").doc("enroll_alice_ok").set({
      authUid: ALICE_UID,
      username: "alice",
      userId: "CH-G-10001",
      userEmail: "alice@example.com",
      courseId: 10,
      courseTitle: "Kotlin Mastery",
      price: "PKR 5,000",
      paymentMethod: "EasyPaisa",
      transactionId: "TID-101",
      enrolledAt: Date.now(),
      status: "Pending",
      receiptImage: "",
      updatedAt: pastTimestamp(),
    })
  );

  // Alice cannot self-approve
  await assertFails(
    aliceDb.collection("enrollments").doc("enroll_alice_ok").update({
      status: "Accepted",
      updatedAt: pastTimestamp(),
    })
  );

  // Alice cannot read Bob's enrollment or query all enrollments
  await assertFails(aliceDb.collection("enrollments").doc("enroll_bob").get());
  await assertFails(aliceDb.collection("enrollments").get());

  // Alice CAN query her own enrollments
  await assertSucceeds(
    aliceDb.collection("enrollments").where("authUid", "==", ALICE_UID).get()
  );

  // Admin CAN approve Alice's enrollment
  await assertSucceeds(
    adminDb.collection("enrollments").doc("enroll_alice_ok").update({
      status: "Accepted",
      updatedAt: pastTimestamp(),
    })
  );
});

// --- 6. PROMO CODES & CONSTRAINED REDEMPTION ---

test("Promo codes: admin manages, signed-in student can get and redeem increment only", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertSucceeds(
    adminDb.collection("promo_codes").doc("SAVE20").set({
      code: "SAVE20",
      discountType: "PERCENT",
      discountValue: 20,
      maxTotalUses: 5,
      currentUses: 0,
      active: true,
      usedBy: [],
      createdAt: Date.now(),
      expiresAt: 0,
      updatedAt: pastTimestamp(),
    })
  );

  // Student can get single code, cannot list all codes
  await assertSucceeds(aliceDb.collection("promo_codes").doc("SAVE20").get());
  await assertFails(aliceDb.collection("promo_codes").get());

  // Student cannot tamper with discountValue
  await assertFails(
    aliceDb.collection("promo_codes").doc("SAVE20").update({
      discountValue: 100,
    })
  );

  // Valid single redemption increment succeeds
  await assertSucceeds(
    aliceDb.collection("promo_codes").doc("SAVE20").update({
      currentUses: 1,
      usedBy: ["CH-G-10001"],
    })
  );
});

// --- 7. COURSE REQUESTS & REVIEWS ---

test("Course requests & reviews enforce ownership and ID sanitization", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("course_requests").doc("req_alice_1").set({
      authUid: ALICE_UID,
      id: "req_alice_1",
      username: "alice",
      username_lowercase: "alice",
      userId: "CH-G-10001",
      userEmail: "alice@example.com",
      requestedTitle: "Compose Multiplatform",
      details: "Deep dive",
      preferredLevel: "Intermediate",
      status: "Under Review",
      createdAt: Date.now(),
      adminNotes: "",
      updatedAt: pastTimestamp(),
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("course_requests").doc("req_alice_1").get());
  await assertFails(bobDb.collection("course_requests").get());

  // Invalid ID rejected
  await assertFails(
    aliceDb.collection("reviews").doc("bad id!@#").set({
      authUid: ALICE_UID,
      courseId: "course_kotlin",
      authorName: "Alice",
      rating: 5,
      comment: "Great!",
      timestamp: Date.now(),
      createdAt: pastTimestamp(),
    })
  );

  // Valid review succeeds and Bob cannot delete Alice's review
  await assertSucceeds(
    aliceDb.collection("reviews").doc("review_1").set({
      authUid: ALICE_UID,
      id: 1,
      courseId: "course_kotlin",
      authorName: "Alice",
      role: "Student",
      rating: 5.0,
      comment: "Excellent!",
      timestamp: Date.now(),
      createdAt: pastTimestamp(),
    })
  );
  await assertFails(bobDb.collection("reviews").doc("review_1").delete());
});

// --- 8. SINGLE MASTER OWNER ADMIN PROTECTION & LEGACY ADMIN DELETION ---

test("Master Owner Admin (Google junaidallied6@gmail.com) cannot be deleted or flagged for grace deletion, while Master Owner CAN delete legacy admins and password stubs", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminRoot = ctx.firestore();
    // Seed Google Master Owner Admin doc
    await adminRoot.collection("users").doc("master_owner").set({
      authUid: ADMIN_UID,
      username: "Junaid Allied",
      passwordHash: "GOOGLE_AUTH_TOKEN",
      userId: "CH-G-10000",
      email: ADMIN_EMAIL,
      email_lowercase: ADMIN_EMAIL,
      isAdmin: true,
      createdAt: Date.now(),
      isEmailVerified: true,
      updatedAt: pastTimestamp(),
    });
    // Seed a legacy password-based "junaid" stub
    await adminRoot.collection("users").doc("junaid").set({
      authUid: BOB_UID,
      username: "junaid",
      passwordHash: "junaid123",
      userId: "CH-72941",
      email: ADMIN_EMAIL,
      email_lowercase: ADMIN_EMAIL,
      isAdmin: true,
      createdAt: Date.now(),
      isEmailVerified: true,
      updatedAt: pastTimestamp(),
    });
    // Seed a legacy other admin account
    await adminRoot.collection("users").doc("legacy_admin").set({
      authUid: ALICE_UID,
      username: "legacy_admin",
      passwordHash: "secret",
      userId: "CH-99991",
      email: "legacy.admin@example.com",
      email_lowercase: "legacy.admin@example.com",
      isAdmin: true,
      createdAt: Date.now(),
      isEmailVerified: true,
      updatedAt: pastTimestamp(),
    });
    // Seed legacy /admins registry entry for Alice
    await adminRoot.collection("admins").doc(ALICE_UID).set({ role: "admin" });
  });

  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "legacy.admin@example.com",
    email_verified: true,
  }).firestore();

  // Legacy /admins/{uid} entry grants ZERO admin rights
  await assertFails(aliceDb.collection("users").get());
  await assertFails(aliceDb.collection("users").doc("master_owner").delete());
  await assertFails(aliceDb.collection("admins").doc(ALICE_UID).get());

  // Master Owner doc CANNOT be deleted (not even by ADMIN_UID) or scheduled for grace deletion
  await assertFails(adminDb.collection("users").doc("master_owner").delete());
  await assertFails(
    adminDb.collection("users").doc("master_owner").update({
      deletionRequestedAt: Date.now(),
      deletionGraceEndsAt: Date.now() + 86400000,
      updatedAt: pastTimestamp(),
    })
  );
  await assertFails(
    adminDb.collection("users").doc("master_owner").update({
      isAdmin: false,
      updatedAt: pastTimestamp(),
    })
  );

  // Master Owner CAN delete legacy admin accounts and the old password-based "junaid" stub
  await assertSucceeds(adminDb.collection("users").doc("legacy_admin").delete());
  await assertSucceeds(adminDb.collection("users").doc("junaid").delete());

  // Non-master user cannot spoof creation with Master Owner email
  await assertFails(
    aliceDb.collection("users").doc("spoof_master").set({
      authUid: ALICE_UID,
      username: "spoof_master",
      passwordHash: "GOOGLE_AUTH_TOKEN",
      userId: "CH-G-99999",
      email: ADMIN_EMAIL,
      email_lowercase: ADMIN_EMAIL,
      isAdmin: false,
      createdAt: Date.now(),
      updatedAt: pastTimestamp(),
    })
  );
});

// --- 9. AI COACH CHAT HISTORY PER-USER PRIVACY & SCHEMA ---

test("Coach chat messages: owner can create, list, update text/updatedAt, and delete; unauthenticated and cross-user access denied", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();

  const aliceMessagesRef = aliceDb.collection("coach_chats").doc(ALICE_UID).collection("messages");
  const bobViewAliceRef = bobDb.collection("coach_chats").doc(ALICE_UID).collection("messages");

  // Unauthenticated cannot list or write
  await assertFails(
    unauthDb.collection("coach_chats").doc(ALICE_UID).collection("messages").get()
  );

  // Valid message creation succeeds (matches Kotlin create payload)
  const createdAt = pastTimestamp();
  await assertSucceeds(
    aliceMessagesRef.doc("msg_1").set({
      id: "msg_1",
      authUid: ALICE_UID,
      sender: "USER",
      text: "Which Kotlin course should I take first?",
      timestamp: Date.now(),
      createdAt: createdAt,
      updatedAt: createdAt,
    })
  );

  // Owner can list ordered messages
  await assertSucceeds(aliceMessagesRef.orderBy("timestamp", "asc").get());

  // Invalid sender enum or ghost field rejected
  await assertFails(
    aliceMessagesRef.doc("msg_bad_sender").set({
      id: "msg_bad_sender",
      authUid: ALICE_UID,
      sender: "SYSTEM",
      text: "Bad sender",
      timestamp: Date.now(),
      createdAt: pastTimestamp(),
      updatedAt: pastTimestamp(),
    })
  );
  await assertFails(
    aliceMessagesRef.doc("msg_ghost").set({
      id: "msg_ghost",
      authUid: ALICE_UID,
      sender: "COACH",
      text: "Hello",
      timestamp: Date.now(),
      ghost: true,
      createdAt: pastTimestamp(),
      updatedAt: pastTimestamp(),
    })
  );

  // Cross-user read, list, create, delete all fail
  await assertFails(bobViewAliceRef.doc("msg_1").get());
  await assertFails(bobViewAliceRef.get());
  await assertFails(
    bobViewAliceRef.doc("msg_hijack").set({
      id: "msg_hijack",
      authUid: BOB_UID,
      sender: "USER",
      text: "Hijack",
      timestamp: Date.now(),
      createdAt: pastTimestamp(),
      updatedAt: pastTimestamp(),
    })
  );
  await assertFails(bobViewAliceRef.doc("msg_1").delete());

  // Owner can delete own message (Clear & Restart chat)
  await assertSucceeds(aliceMessagesRef.doc("msg_1").delete());
});


