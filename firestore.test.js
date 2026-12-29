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
const ADMIN_EMAIL = "invador01@gmail.com";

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

test("Unauthenticated user cannot read or write citizen profiles or saved schemes", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("user_profiles").doc(ALICE_UID).get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("saved_schemes").get()
  );
  await assertFails(unauth.collection("schemes").where("verificationStatus", "==", "Published").get());
  await assertFails(unauth.collection("audit_logs").get());
});

test("Owner can create and partially update own user_profile; cross-user & role escalation denied", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("user_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Citizen",
      email: "alice@example.com",
      preferredLanguage: "ta",
      residenceState: "Tamil Nadu",
      areaType: "rural",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Partial update preserving createdAt
  await assertSucceeds(
    alice.collection("user_profiles").doc(ALICE_UID).update({
      preferredLanguage: "en",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / role escalation
  await assertFails(
    alice.collection("user_profiles").doc(ALICE_UID).update({
      role: "SUPER_ADMIN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject cross-user read and list
  await assertFails(bob.collection("user_profiles").doc(ALICE_UID).get());
  await assertFails(alice.collection("user_profiles").get());

  // Reject future timestamp
  await assertFails(
    bob.collection("user_profiles").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      preferredLanguage: "en",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Saved schemes subcollection strictly isolated to owner and validates https officialUrl", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice
      .collection("users")
      .doc(ALICE_UID)
      .collection("saved_schemes")
      .doc("pmay_g")
      .set({
        userId: ALICE_UID,
        schemeId: "pmay_g",
        schemeTitle: "Pradhan Mantri Awaas Yojana - Gramin",
        authority: "CENTRAL",
        officialUrl: "https://pmayg.nic.in",
        notes: "Check Awaas+ list with BDO",
        createdAt: past,
        updatedAt: past,
      })
  );

  // Empty or owned list succeeds
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("saved_schemes").get()
  );

  // Reject insecure http:// URL
  await assertFails(
    alice
      .collection("users")
      .doc(ALICE_UID)
      .collection("saved_schemes")
      .doc("bad_url")
      .set({
        userId: ALICE_UID,
        schemeId: "bad_url",
        schemeTitle: "Bad URL",
        authority: "CENTRAL",
        officialUrl: "http://example.com",
        createdAt: past,
        updatedAt: past,
      })
  );

  // Reject cross-user access
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("saved_schemes").doc("pmay_g").get()
  );
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("saved_schemes").get()
  );
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("saved_schemes").doc("pmay_g").delete()
  );
});

test("Eligibility checks allow owner create/list/delete and deny update or cross-user access", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    alice
      .collection("users")
      .doc(ALICE_UID)
      .collection("eligibility_checks")
      .doc("chk_1")
      .set({
        userId: ALICE_UID,
        profileSummary: "TN · Rural · Age 34 · Farmer",
        potentiallyEligibleCount: 3,
        needsInfoCount: 2,
        topSchemeIds: ["pm_kisan", "tn_agri_support", "pmay_g"],
        createdAt: past,
      })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("eligibility_checks").get()
  );
  await assertFails(
    alice
      .collection("users")
      .doc(ALICE_UID)
      .collection("eligibility_checks")
      .doc("chk_1")
      .update({ potentiallyEligibleCount: 99 })
  );
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("eligibility_checks").get()
  );
});

test("Published schemes readable by signed-in users via filtered query; writes require verified admin", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const spoofedAdmin = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  const verifiedAdmin = testEnv
    .authenticatedContext("admin_uid", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const past = new Date(Date.now() - 4000);

  // Regular user & unverified email admin cannot write schemes
  await assertFails(
    alice.collection("schemes").doc("pmay_g").set({
      schemeCode: "PMAY-G",
      title: "PMAY Gramin",
      authority: "CENTRAL",
      category: "housing",
      verificationStatus: "Published",
      operationalStatus: "Active",
      officialUrl: "https://pmayg.nic.in",
      lastVerifiedDate: "Dec 2026",
      updatedAt: past,
    })
  );
  await assertFails(
    spoofedAdmin.collection("schemes").doc("pmay_g").set({
      schemeCode: "PMAY-G",
      title: "PMAY Gramin",
      authority: "CENTRAL",
      category: "housing",
      verificationStatus: "Published",
      operationalStatus: "Active",
      officialUrl: "https://pmayg.nic.in",
      lastVerifiedDate: "Dec 2026",
      updatedAt: past,
    })
  );

  // Verified admin can publish
  await assertSucceeds(
    verifiedAdmin.collection("schemes").doc("pmay_g").set({
      schemeCode: "PMAY-G",
      title: "PMAY Gramin",
      authority: "CENTRAL",
      category: "housing",
      verificationStatus: "Published",
      operationalStatus: "Active",
      officialUrl: "https://pmayg.nic.in",
      lastVerifiedDate: "Dec 2026",
      updatedAt: past,
    })
  );

  // Signed-in user can query only Published schemes
  await assertSucceeds(
    alice.collection("schemes").where("verificationStatus", "==", "Published").get()
  );
  // Unfiltered query denied
  await assertFails(alice.collection("schemes").get());
});

test("Audit logs and admin_users deny client writes and restrict reads", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const verifiedAdmin = testEnv
    .authenticatedContext("admin_uid", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  await assertFails(alice.collection("audit_logs").get());
  await assertFails(
    verifiedAdmin.collection("audit_logs").doc("log_1").set({
      actorUid: "admin_uid",
      action: "PUBLISH",
      targetPath: "schemes/pmay_g",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(verifiedAdmin.collection("audit_logs").get());
});
