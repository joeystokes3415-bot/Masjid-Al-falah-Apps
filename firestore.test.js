const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const JAMAAH_UID = "jamaah_001";
const OTHER_UID = "jamaah_002";
const DKM_UID = "dkm_admin_001";
const DKM_EMAIL = "joeystokes3415@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

function validJamaahProfile(uid, username = "ahmad_pertani", now = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    username,
    usernameLower: username.toLowerCase(),
    displayName: "Ahmad Fauzi",
    role: "jamaah",
    label: "Jama'ah",
    bio: "Jama'ah Masjid Al-Falah Pertani",
    banned: false,
    banReason: "",
    postCount: 0,
    createdAt: now,
    updatedAt: now,
  };
}

function validThread(authorId, username = "ahmad_pertani", role = "jamaah", label = "Jama'ah", now = new Date(Date.now() - 1000)) {
  return {
    authorId,
    authorUsername: username,
    authorName: "Ahmad Fauzi",
    authorRole: role,
    authorLabel: label,
    category: "Kajian",
    description: "Assalamu'alaikum, kajian ba'da maghrib hari ini membahas fiqih puasa.",
    mediaType: "none",
    likesCount: 0,
    commentsCount: 0,
    pinned: false,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user cannot read or write threads or profiles", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("threads").get());
  await assertFails(unauth.collection("users").doc(JAMAAH_UID).get());
  await assertFails(unauth.collection("users").doc(JAMAAH_UID).set(validJamaahProfile(JAMAAH_UID)));
});

test("Jamaah can register profile and cannot self-promote to DKM", async () => {
  const jamaahDb = testEnv.authenticatedContext(JAMAAH_UID).firestore();
  await assertSucceeds(
    jamaahDb.collection("users").doc(JAMAAH_UID).set(validJamaahProfile(JAMAAH_UID))
  );
  // Cannot self-register as DKM
  const dkmAttempt = validJamaahProfile(OTHER_UID, "impostor_dkm");
  dkmAttempt.role = "dkm";
  dkmAttempt.label = "DKM";
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  await assertFails(otherDb.collection("users").doc(OTHER_UID).set(dkmAttempt));
  // Cannot self-promote via update
  await assertFails(
    jamaahDb.collection("users").doc(JAMAAH_UID).update({
      role: "dkm",
      label: "DKM",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Cannot list all users as non-DKM
  await assertFails(jamaahDb.collection("users").get());
});

test("Bootstrap DKM can register, list all users, ban/unban, and edit mosque config", async () => {
  const dkmDb = testEnv
    .authenticatedContext(DKM_UID, { email: DKM_EMAIL, email_verified: true })
    .firestore();
  const jamaahDb = testEnv.authenticatedContext(JAMAAH_UID).firestore();

  const dkmProfile = validJamaahProfile(DKM_UID, "ketua_dkm");
  dkmProfile.role = "dkm";
  dkmProfile.label = "DKM";

  await assertSucceeds(dkmDb.collection("users").doc(DKM_UID).set(dkmProfile));
  await assertSucceeds(jamaahDb.collection("users").doc(JAMAAH_UID).set(validJamaahProfile(JAMAAH_UID)));

  // DKM can list all users
  await assertSucceeds(dkmDb.collection("users").get());

  // DKM can ban jamaah
  await assertSucceeds(
    dkmDb.collection("users").doc(JAMAAH_UID).update({
      banned: true,
      banReason: "Pelanggaran adab diskusi",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Banned jamaah cannot create thread or unban self
  await assertFails(
    jamaahDb.collection("threads").doc("thread_banned").set(validThread(JAMAAH_UID))
  );
  await assertFails(
    jamaahDb.collection("users").doc(JAMAAH_UID).update({
      banned: false,
      banReason: "",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // DKM can update mosque config
  await assertSucceeds(
    dkmDb.collection("mosque_config").doc("main").set({
      mosqueName: "Masjid Al-Falah Pertani",
      address: "Jl. Pertani, Jakarta Selatan",
      dailyAnnouncement: "Kajian rutin ba'da maghrib.",
      ramadhanTargetEpochMs: 1802019600000,
      updatedBy: DKM_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Active jamaah can create thread, toggle like, and comment", async () => {
  const jamaahDb = testEnv.authenticatedContext(JAMAAH_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  await assertSucceeds(jamaahDb.collection("users").doc(JAMAAH_UID).set(validJamaahProfile(JAMAAH_UID)));
  await assertSucceeds(otherDb.collection("users").doc(OTHER_UID).set(validJamaahProfile(OTHER_UID, "siti_pertani")));

  await assertSucceeds(
    jamaahDb.collection("threads").doc("thread_1").set(validThread(JAMAAH_UID))
  );

  // Like by other user
  await assertSucceeds(
    otherDb.collection("threads").doc("thread_1").collection("likes").doc(OTHER_UID).set({
      userId: OTHER_UID,
      createdAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    otherDb.collection("threads").doc("thread_1").update({
      likesCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Comment by other user
  await assertSucceeds(
    otherDb.collection("threads").doc("thread_1").collection("comments").doc("c_1").set({
      threadId: "thread_1",
      authorId: OTHER_UID,
      authorUsername: "siti_pertani",
      authorName: "Siti Rahma",
      authorRole: "jamaah",
      authorLabel: "Jama'ah",
      text: "MasyaAllah, terima kasih informasinya.",
      createdAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    otherDb.collection("threads").doc("thread_1").update({
      commentsCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    jamaahDb.collection("threads").doc("thread_future").set(
      validThread(JAMAAH_UID, "ahmad_pertani", "jamaah", "Jama'ah", new Date(Date.now() + 60000))
    )
  );
});

test("Email spoofing with unverified email cannot gain DKM privilege", async () => {
  const spoofDb = testEnv
    .authenticatedContext("spoof_uid", { email: DKM_EMAIL, email_verified: false })
    .firestore();
  const spoofProfile = validJamaahProfile("spoof_uid", "spoof_admin");
  spoofProfile.role = "dkm";
  spoofProfile.label = "DKM";
  await assertFails(spoofDb.collection("users").doc("spoof_uid").set(spoofProfile));
});

test("DKM can invite new DKM by email without removing existing DKM", async () => {
  const dkmDb = testEnv
    .authenticatedContext(DKM_UID, { email: DKM_EMAIL, email_verified: true })
    .firestore();
  const newDkmEmail = "pengurus.baru@example.com";
  const newDkmDb = testEnv
    .authenticatedContext("dkm_new_002", { email: newDkmEmail, email_verified: true })
    .firestore();
  const jamaahDb = testEnv.authenticatedContext(JAMAAH_UID).firestore();

  const dkmProfile = validJamaahProfile(DKM_UID, "ketua_dkm");
  dkmProfile.role = "dkm";
  dkmProfile.label = "DKM";
  await assertSucceeds(dkmDb.collection("users").doc(DKM_UID).set(dkmProfile));

  // Jamaah cannot invite DKM
  await assertFails(
    jamaahDb.collection("dkm_invites").doc(newDkmEmail).set({
      emailLower: newDkmEmail,
      addedBy: JAMAAH_UID,
      addedAt: new Date(Date.now() - 500),
    })
  );

  // Existing DKM invites new DKM by email
  await assertSucceeds(
    dkmDb.collection("dkm_invites").doc(newDkmEmail).set({
      emailLower: newDkmEmail,
      displayNote: "Sekretaris DKM",
      addedBy: DKM_UID,
      addedAt: new Date(Date.now() - 500),
    })
  );

  // Bootstrap DKM invite doc cannot be deleted
  await assertFails(dkmDb.collection("dkm_invites").doc(DKM_EMAIL).delete());

  // Invited user can register directly with DKM role
  const newDkmProfile = validJamaahProfile("dkm_new_002", "sekretaris_dkm");
  newDkmProfile.role = "dkm";
  newDkmProfile.label = "DKM";
  await assertSucceeds(newDkmDb.collection("users").doc("dkm_new_002").set(newDkmProfile));

  // New DKM can also list all users
  await assertSucceeds(newDkmDb.collection("users").get());
});

test("Notifications allow DKM-only kajian alerts and jamaah thread alerts", async () => {
  const dkmDb = testEnv
    .authenticatedContext(DKM_UID, { email: DKM_EMAIL, email_verified: true })
    .firestore();
  const jamaahDb = testEnv.authenticatedContext(JAMAAH_UID).firestore();

  await assertSucceeds(jamaahDb.collection("users").doc(JAMAAH_UID).set(validJamaahProfile(JAMAAH_UID)));

  // Jamaah CANNOT send kajian notification
  await assertFails(
    jamaahDb.collection("notifications").doc("notif_kajian_bad").set({
      type: "kajian",
      title: "Kajian Palsu",
      message: "Bukan DKM",
      authorId: JAMAAH_UID,
      authorName: "Ahmad Fauzi",
      authorRole: "jamaah",
      createdAt: new Date(Date.now() - 500),
    })
  );

  // Jamaah CAN send thread notification
  await assertSucceeds(
    jamaahDb.collection("notifications").doc("notif_thread_ok").set({
      type: "thread",
      title: "Postingan Baru @ahmad_pertani",
      message: "Dokumentasi kerja bakti pagi ini",
      authorId: JAMAAH_UID,
      authorName: "Ahmad Fauzi",
      authorRole: "jamaah",
      threadId: "thread_1",
      createdAt: new Date(Date.now() - 500),
    })
  );

  // DKM CAN send kajian notification
  await assertSucceeds(
    dkmDb.collection("notifications").doc("notif_kajian_ok").set({
      type: "kajian",
      title: "Kajian Ba'da Maghrib",
      message: "Bersama Ustadz H. Rahmat membahas adab ramadhan.",
      authorId: DKM_UID,
      authorName: "Pengurus DKM",
      authorRole: "dkm",
      createdAt: new Date(Date.now() - 500),
    })
  );
});

test("Only opted-in users sharing location are visible to non-DKM filtered queries", async () => {
  const jamaahDb = testEnv.authenticatedContext(JAMAAH_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();

  const privateUser = validJamaahProfile(JAMAAH_UID, "user_privat");
  const sharingUser = validJamaahProfile(OTHER_UID, "user_berbagi");
  await assertSucceeds(jamaahDb.collection("users").doc(JAMAAH_UID).set(privateUser));
  await assertSucceeds(otherDb.collection("users").doc(OTHER_UID).set(sharingUser));

  // User opts in to share location
  await assertSucceeds(
    otherDb.collection("users").doc(OTHER_UID).update({
      shareLocation: true,
      latitude: -6.2546,
      longitude: 106.8427,
      addressText: "Jl. Pertani No. 12, Duren Tiga, Jakarta Selatan",
      locationUpdatedAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Filtered query for shareLocation == true succeeds for jama'ah
  const snap = await assertSucceeds(
    jamaahDb.collection("users").where("shareLocation", "==", true).get()
  );
  if (snap.docs.length !== 1 || snap.docs[0].id !== OTHER_UID) {
    throw new Error("Expected only opted-in user in nearby query");
  }
});

test("Username edit, online presence, and DKM-only verified blue checkmark", async () => {
  const dkmDb = testEnv
    .authenticatedContext(DKM_UID, { email: DKM_EMAIL, email_verified: true })
    .firestore();
  const jamaahDb = testEnv.authenticatedContext(JAMAAH_UID).firestore();

  const dkmProfile = validJamaahProfile(DKM_UID, "ketua_dkm");
  dkmProfile.role = "dkm";
  dkmProfile.label = "DKM";
  await assertSucceeds(dkmDb.collection("users").doc(DKM_UID).set(dkmProfile));
  await assertSucceeds(jamaahDb.collection("users").doc(JAMAAH_UID).set(validJamaahProfile(JAMAAH_UID)));

  // Jamaah CANNOT self-register with verified: true
  const spoofVerified = validJamaahProfile(OTHER_UID, "spoof_verified");
  spoofVerified.verified = true;
  await assertFails(
    testEnv.authenticatedContext(OTHER_UID).firestore().collection("users").doc(OTHER_UID).set(spoofVerified)
  );

  // Jamaah CANNOT self-grant verified blue checkmark via update
  await assertFails(
    jamaahDb.collection("users").doc(JAMAAH_UID).update({
      verified: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Jamaah CAN edit own username (matching lowercase) and update online presence
  await assertSucceeds(
    jamaahDb.collection("users").doc(JAMAAH_UID).update({
      username: "Ahmad_Baru",
      usernameLower: "ahmad_baru",
      online: true,
      lastSeenAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Jamaah CANNOT mismatch username and usernameLower
  await assertFails(
    jamaahDb.collection("users").doc(JAMAAH_UID).update({
      username: "Ahmad_Salah",
      usernameLower: "ahmad_beda",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // DKM CAN edit own username too
  await assertSucceeds(
    dkmDb.collection("users").doc(DKM_UID).update({
      username: "DKM_AlFalah",
      usernameLower: "dkm_alfalah",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // DKM CAN grant blue verified checkmark to both jamaah and DKM
  await assertSucceeds(
    dkmDb.collection("users").doc(JAMAAH_UID).update({
      verified: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    dkmDb.collection("users").doc(DKM_UID).update({
      verified: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Already-verified jamaah CANNOT self-revoke or tamper with verified field
  await assertFails(
    jamaahDb.collection("users").doc(JAMAAH_UID).update({
      verified: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});


