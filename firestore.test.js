const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_vudoan_uid";
const ADMIN_EMAIL = "Vudoan211510@gmail.com";
const ALICE_UID = "alice_surveyor_01";
const ALICE_EMAIL = "alice.surveyor@gmail.com";
const BOB_UID = "bob_surveyor_02";
const BOB_EMAIL = "bob.surveyor@gmail.com";
const ALICE_DEVICE = "DSID-A1B2-C3D4-E5F6";
const BOB_DEVICE = "DSID-9988-7766-5544";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminDb() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
}

function userDb(uid, email, verified = true) {
  return testEnv.authenticatedContext(uid, {
    email,
    email_verified: verified,
  }).firestore();
}

function makeValidStage(overrides = {}) {
  return {
    surveyTimeText: "11/12/2026 08:30",
    fwdPort: 6.42,
    fwdStbd: 6.44,
    midPort: 7.10,
    midStbd: 7.12,
    aftPort: 7.80,
    aftStbd: 7.82,
    waterDensity: 1.022,
    ballastWater: 1200.5,
    fuelOil: 340.0,
    dieselOil: 65.0,
    freshWater: 180.0,
    others: 25.0,
    ...overrides,
  };
}

function makeValidVessel(uid, ts, overrides = {}) {
  return {
    userId: uid,
    name: "MV PACIFIC HORIZON",
    imoNumber: "9482103",
    callSign: "3WXY",
    flag: "Panama",
    lbp: 182.5,
    lightShip: 8450.0,
    dwt: 56800.0,
    stdDensity: 1.025,
    fwdMarkDist: 1.8,
    midMarkDist: 0.0,
    aftMarkDist: 2.4,
    hydrostaticRows: [
      { draft: 4.0, displacement: 18200.0, tpc: 52.4, lcf: 1.2, mtc: 640.0 },
      { draft: 8.0, displacement: 40100.0, tpc: 56.8, lcf: -0.8, mtc: 745.0 },
    ],
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function makeValidSurvey(uid, vesselId, ts, overrides = {}) {
  return {
    userId: uid,
    vesselId,
    vesselName: "MV PACIFIC HORIZON",
    imoNumber: "9482103",
    surveyNumber: "DS-2026-001",
    portName: "Cái Mép",
    cargoName: "Than cám (Steam Coal)",
    surveyType: "LOADING",
    meanMode: "QUARTER_MEAN",
    blQuantity: 45000.0,
    surveyorName: "Nguyễn Văn An",
    chiefOfficerName: "Capt. Trần Bình",
    notes: "Thời tiết biển êm, sóng cấp 1.",
    status: "COMPLETED",
    initialStage: makeValidStage({ fwdPort: 3.10, fwdStbd: 3.12, midPort: 3.60, midStbd: 3.60, aftPort: 4.15, aftStbd: 4.15 }),
    finalStage: makeValidStage(),
    hasFinalStage: true,
    cargoWeight: 44920.5,
    shipConstant: 142.3,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function makeIssuedLicense(keyCode, deviceId, planType, ts, overrides = {}) {
  return {
    keyCode,
    boundDeviceId: deviceId,
    targetEmail: ALICE_EMAIL.toLowerCase(),
    planType,
    durationDays: planType === "ONE_YEAR" ? 365 : 0,
    status: "ISSUED",
    issuedByUid: ADMIN_UID,
    issuedByEmail: ADMIN_EMAIL.toLowerCase(),
    claimedByUid: "",
    claimedByEmail: "",
    note: "Supramax Chief Officer",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function makeLicenseRequest(uid, email, deviceId, planType, ts, overrides = {}) {
  return {
    userId: uid,
    userEmail: email.toLowerCase(),
    displayName: "Surveyor Alice",
    deviceId,
    requestedPlan: planType,
    note: "Xin cấp key cho máy công tác trên tàu",
    status: "PENDING",
    issuedKeyCode: "",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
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

test("Admin (Vudoan211510@gmail.com, verified) can issue, list, and revoke 1-year and lifetime license keys", async () => {
  const db = adminDb();
  const ts = new Date(Date.now() - 2000);

  const keyOneYear = "DS1Y-8A4F-19C2-E7B0";
  const keyLifetime = "DSLT-7C3E-55D1-K9M4";

  await assertSucceeds(
    db.collection("licenses").doc(keyOneYear).set(makeIssuedLicense(keyOneYear, ALICE_DEVICE, "ONE_YEAR", ts))
  );
  await assertSucceeds(
    db.collection("licenses").doc(keyLifetime).set(makeIssuedLicense(keyLifetime, BOB_DEVICE, "LIFETIME", ts, { targetEmail: "" }))
  );

  // Admin can list all licenses
  await assertSucceeds(db.collection("licenses").get());

  // Admin can revoke a license
  await assertSucceeds(
    db.collection("licenses").doc(keyOneYear).update({
      status: "REVOKED",
      note: "Đã thu hồi key",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Email spoofing & non-admin privilege escalation on /licenses are rejected", async () => {
  const ts = new Date(Date.now() - 2000);
  const keyCode = "DS1Y-FAKE-0000-0001";

  // Unverified admin email must be rejected (Email Spoofing Test)
  const unverifiedAdminDb = userDb("spoof_uid", ADMIN_EMAIL, false);
  await assertFails(
    unverifiedAdminDb.collection("licenses").doc(keyCode).set(
      makeIssuedLicense(keyCode, ALICE_DEVICE, "ONE_YEAR", ts, { issuedByUid: "spoof_uid" })
    )
  );
  await assertFails(unverifiedAdminDb.collection("licenses").get());

  // Normal user cannot create or list all licenses
  const aliceDb = userDb(ALICE_UID, ALICE_EMAIL, true);
  await assertFails(
    aliceDb.collection("licenses").doc(keyCode).set(
      makeIssuedLicense(keyCode, ALICE_DEVICE, "LIFETIME", ts, { issuedByUid: ALICE_UID, issuedByEmail: ALICE_EMAIL })
    )
  );
  await assertFails(aliceDb.collection("licenses").get());

  // Unauthenticated context cannot read or write licenses
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("licenses").doc(keyCode).get());
  await assertFails(unauthDb.collection("licenses").get());
});

test("Direct activation forgery without a real Admin-issued license is denied", async () => {
  const aliceDb = userDb(ALICE_UID, ALICE_EMAIL, true);
  const ts = new Date(Date.now() - 2000);

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("activations").doc(ALICE_DEVICE).set({
      userId: ALICE_UID,
      userEmail: ALICE_EMAIL.toLowerCase(),
      deviceId: ALICE_DEVICE,
      licenseKeyCode: "DSLT-NONEXISTENT-999",
      planType: "LIFETIME",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("User can atomically claim 1-year and lifetime keys for their bound device & email, and forged expiry or cross-user theft fails", async () => {
  const aDb = adminDb();
  const aliceDb = userDb(ALICE_UID, ALICE_EMAIL, true);
  const bobDb = userDb(BOB_UID, BOB_EMAIL, true);
  const ts = new Date(Date.now() - 5000);

  const keyOneYear = "DS1Y-ALIC-365D-KEY1";
  const keyLifetime = "DSLT-ALIC-LIFE-KEY2";

  await assertSucceeds(
    aDb.collection("licenses").doc(keyOneYear).set(makeIssuedLicense(keyOneYear, ALICE_DEVICE, "ONE_YEAR", ts))
  );
  await assertSucceeds(
    aDb.collection("licenses").doc(keyLifetime).set(makeIssuedLicense(keyLifetime, BOB_DEVICE, "LIFETIME", ts, { targetEmail: "" }))
  );

  // Bob cannot read or claim Alice's email-bound key
  await assertFails(bobDb.collection("licenses").doc(keyOneYear).get());
  const bobSpoofExpiry = new Date(Date.now() + 365 * 24 * 60 * 60 * 1000);
  await assertFails(
    bobDb.collection("licenses").doc(keyOneYear).update({
      status: "ACTIVE",
      claimedByUid: BOB_UID,
      claimedByEmail: BOB_EMAIL,
      claimedAt: new Date(Date.now() - 500),
      expiresAt: bobSpoofExpiry,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice cannot forge a 10-year expiry on a 1-year key
  const forgedBatch = aliceDb.batch();
  const forgedExpires = new Date(Date.now() + 3650 * 24 * 60 * 60 * 1000);
  forgedBatch.update(aliceDb.collection("licenses").doc(keyOneYear), {
    status: "ACTIVE",
    claimedByUid: ALICE_UID,
    claimedByEmail: ALICE_EMAIL,
    claimedAt: new Date(Date.now() - 500),
    expiresAt: forgedExpires,
    updatedAt: new Date(Date.now() - 500),
  });
  forgedBatch.set(aliceDb.collection("users").doc(ALICE_UID).collection("activations").doc(ALICE_DEVICE), {
    userId: ALICE_UID,
    userEmail: ALICE_EMAIL,
    deviceId: ALICE_DEVICE,
    licenseKeyCode: keyOneYear,
    planType: "ONE_YEAR",
    expiresAt: forgedExpires,
    createdAt: new Date(Date.now() - 500),
    updatedAt: new Date(Date.now() - 500),
  });
  await assertFails(forgedBatch.commit());

  // Valid 1-year atomic batch claim by Alice succeeds
  const validExpires = new Date(Date.now() + 365 * 24 * 60 * 60 * 1000);
  const validBatch = aliceDb.batch();
  validBatch.update(aliceDb.collection("licenses").doc(keyOneYear), {
    status: "ACTIVE",
    claimedByUid: ALICE_UID,
    claimedByEmail: ALICE_EMAIL,
    claimedAt: new Date(Date.now() - 500),
    expiresAt: validExpires,
    updatedAt: new Date(Date.now() - 500),
  });
  validBatch.set(aliceDb.collection("users").doc(ALICE_UID).collection("activations").doc(ALICE_DEVICE), {
    userId: ALICE_UID,
    userEmail: ALICE_EMAIL,
    deviceId: ALICE_DEVICE,
    licenseKeyCode: keyOneYear,
    planType: "ONE_YEAR",
    expiresAt: validExpires,
    createdAt: new Date(Date.now() - 500),
    updatedAt: new Date(Date.now() - 500),
  });
  await assertSucceeds(validBatch.commit());

  // Alice can observe her own activation and her claimed license
  await assertSucceeds(aliceDb.collection("licenses").doc(keyOneYear).get());
  await assertSucceeds(aliceDb.collection("licenses").where("claimedByUid", "==", ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("activations").doc(ALICE_DEVICE).get());

  // Valid LIFETIME atomic batch claim by Bob on open-email lifetime key (no expiresAt)
  const bobBatch = bobDb.batch();
  bobBatch.update(bobDb.collection("licenses").doc(keyLifetime), {
    status: "ACTIVE",
    claimedByUid: BOB_UID,
    claimedByEmail: BOB_EMAIL,
    claimedAt: new Date(Date.now() - 500),
    updatedAt: new Date(Date.now() - 500),
  });
  bobBatch.set(bobDb.collection("users").doc(BOB_UID).collection("activations").doc(BOB_DEVICE), {
    userId: BOB_UID,
    userEmail: BOB_EMAIL,
    deviceId: BOB_DEVICE,
    licenseKeyCode: keyLifetime,
    planType: "LIFETIME",
    createdAt: new Date(Date.now() - 500),
    updatedAt: new Date(Date.now() - 500),
  });
  await assertSucceeds(bobBatch.commit());

  // Bob cannot read Alice's activation doc
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("activations").doc(ALICE_DEVICE).get());
});

test("LicenseRequest workflow: user submits request, cannot self-approve, Admin lists and fulfills", async () => {
  const aDb = adminDb();
  const aliceDb = userDb(ALICE_UID, ALICE_EMAIL, true);
  const bobDb = userDb(BOB_UID, BOB_EMAIL, true);
  const ts = new Date(Date.now() - 4000);
  const reqId = `${ALICE_UID}_${ALICE_DEVICE}`;

  await assertSucceeds(
    aliceDb.collection("license_requests").doc(reqId).set(
      makeLicenseRequest(ALICE_UID, ALICE_EMAIL, ALICE_DEVICE, "ONE_YEAR", ts)
    )
  );

  // Alice can query her own requests, but cannot list all requests
  await assertSucceeds(aliceDb.collection("license_requests").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("license_requests").get());

  // Alice cannot self-approve
  await assertFails(
    aliceDb.collection("license_requests").doc(reqId).update({
      status: "FULFILLED",
      issuedKeyCode: "DS1Y-SELF-HACK-1234",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot read Alice's request
  await assertFails(bobDb.collection("license_requests").doc(reqId).get());

  // Admin can list all requests and fulfill Alice's request
  await assertSucceeds(aDb.collection("license_requests").get());
  await assertSucceeds(
    aDb.collection("license_requests").doc(reqId).update({
      status: "FULFILLED",
      issuedKeyCode: "DS1Y-ADMN-9988-7766",
      note: "Đã cấp key 1 năm",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Once FULFILLED, Alice cannot overwrite or revert request to PENDING
  await assertFails(
    aliceDb.collection("license_requests").doc(reqId).update({
      status: "PENDING",
      note: "Xin lại",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Bob submits, Admin rejects, then Bob can re-submit updating status -> PENDING
  const bobReqId = `${BOB_UID}_${BOB_DEVICE}`;
  await assertSucceeds(
    bobDb.collection("license_requests").doc(bobReqId).set(
      makeLicenseRequest(BOB_UID, BOB_EMAIL, BOB_DEVICE, "ONE_YEAR", ts)
    )
  );
  await assertSucceeds(
    aDb.collection("license_requests").doc(bobReqId).update({
      status: "REJECTED",
      note: "Thiếu thông tin tàu",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    bobDb.collection("license_requests").doc(bobReqId).update({
      userEmail: BOB_EMAIL.toLowerCase(),
      displayName: "Bob Officer",
      requestedPlan: "LIFETIME",
      note: "MV MORNING ORCHID",
      status: "PENDING",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Existing Vessel & DraftSurvey ownership rules remain enforced", async () => {
  const aliceDb = userDb(ALICE_UID, ALICE_EMAIL, true);
  const bobDb = userDb(BOB_UID, BOB_EMAIL, true);
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vessels").doc("vessel_1").set(
      makeValidVessel(ALICE_UID, created)
    )
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("surveys").doc("survey_1").set(
      makeValidSurvey(ALICE_UID, "vessel_1", created)
    )
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("vessels").doc("vessel_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("surveys").doc("survey_1").get());
});

test("15-day free trial: atomic 4-doc activation succeeds once per device/account, blocks abuse & tampering, and upgrades to 1-Year", async () => {
  const aDb = adminDb();
  const aliceDb = userDb(ALICE_UID, ALICE_EMAIL, true);
  const bobDb = userDb(BOB_UID, BOB_EMAIL, true);
  const now = Date.now();
  const createdTs = new Date(now - 1000);
  const trialExpires = new Date(now + 15 * 24 * 60 * 60 * 1000);
  const trialKey = `DSTR-${ALICE_DEVICE}`;

  function buildTrialBatch(db, uid, email, deviceId, expiresDate) {
    const key = `DSTR-${deviceId}`;
    const b = db.batch();
    b.set(db.collection("trial_devices").doc(deviceId), {
      deviceId,
      claimedByUid: uid,
      licenseKeyCode: key,
      createdAt: createdTs,
      expiresAt: expiresDate,
    });
    b.set(db.collection("user_trial_claims").doc(uid), {
      userId: uid,
      userEmail: email.toLowerCase(),
      deviceId,
      licenseKeyCode: key,
      createdAt: createdTs,
      expiresAt: expiresDate,
    });
    b.set(db.collection("licenses").doc(key), {
      keyCode: key,
      boundDeviceId: deviceId,
      targetEmail: email.toLowerCase(),
      planType: "TRIAL_15D",
      durationDays: 15,
      status: "ACTIVE",
      issuedByUid: uid,
      issuedByEmail: email.toLowerCase(),
      claimedByUid: uid,
      claimedByEmail: email.toLowerCase(),
      note: "Dùng thử miễn phí 15 ngày",
      createdAt: createdTs,
      updatedAt: createdTs,
      claimedAt: createdTs,
      expiresAt: expiresDate,
    });
    b.set(db.collection("users").doc(uid).collection("activations").doc(deviceId), {
      userId: uid,
      userEmail: email.toLowerCase(),
      deviceId,
      licenseKeyCode: key,
      planType: "TRIAL_15D",
      createdAt: createdTs,
      updatedAt: createdTs,
      expiresAt: expiresDate,
    });
    return b;
  }

  // Forged 60-day trial by Bob fails
  const forgedExpires = new Date(now + 60 * 24 * 60 * 60 * 1000);
  await assertFails(buildTrialBatch(bobDb, BOB_UID, BOB_EMAIL, BOB_DEVICE, forgedExpires).commit());

  // Valid 15-day trial for Alice on ALICE_DEVICE succeeds
  await assertSucceeds(buildTrialBatch(aliceDb, ALICE_UID, ALICE_EMAIL, ALICE_DEVICE, trialExpires).commit());

  // Alice can read her trial lock & license; Bob cannot list trial_devices or read Alice's user_trial_claims
  await assertSucceeds(aliceDb.collection("trial_devices").doc(ALICE_DEVICE).get());
  await assertSucceeds(aliceDb.collection("user_trial_claims").doc(ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("licenses").doc(trialKey).get());
  await assertFails(bobDb.collection("trial_devices").get());
  await assertFails(bobDb.collection("user_trial_claims").doc(ALICE_UID).get());

  // Bob using a different Google account on ALICE_DEVICE is blocked from a second trial
  await assertFails(buildTrialBatch(bobDb, BOB_UID, BOB_EMAIL, ALICE_DEVICE, trialExpires).commit());

  // Alice switching to a second device BOB_DEVICE is blocked from a second trial
  await assertFails(buildTrialBatch(aliceDb, ALICE_UID, ALICE_EMAIL, BOB_DEVICE, trialExpires).commit());

  // Alice cannot delete her trial locks
  await assertFails(aliceDb.collection("trial_devices").doc(ALICE_DEVICE).delete());
  await assertFails(aliceDb.collection("user_trial_claims").doc(ALICE_UID).delete());

  // Admin can list all trial locks & licenses, and Alice can upgrade her trial to an Admin 1-Year key
  await assertSucceeds(aDb.collection("trial_devices").get());
  await assertSucceeds(aDb.collection("user_trial_claims").get());
  const paidKey = "DS1Y-UPGR-1234-5678";
  await assertSucceeds(aDb.collection("licenses").doc(paidKey).set(makeIssuedLicense(paidKey, ALICE_DEVICE, "ONE_YEAR", createdTs)));

  const yearExpires = new Date(now + 365 * 24 * 60 * 60 * 1000);
  const upgradeBatch = aliceDb.batch();
  upgradeBatch.update(aliceDb.collection("licenses").doc(paidKey), {
    status: "ACTIVE",
    claimedByUid: ALICE_UID,
    claimedByEmail: ALICE_EMAIL.toLowerCase(),
    claimedAt: new Date(Date.now() - 200),
    expiresAt: yearExpires,
    updatedAt: new Date(Date.now() - 200),
  });
  upgradeBatch.update(aliceDb.collection("users").doc(ALICE_UID).collection("activations").doc(ALICE_DEVICE), {
    userEmail: ALICE_EMAIL.toLowerCase(),
    licenseKeyCode: paidKey,
    planType: "ONE_YEAR",
    expiresAt: yearExpires,
    updatedAt: new Date(Date.now() - 200),
  });
  await assertSucceeds(upgradeBatch.commit());
});
