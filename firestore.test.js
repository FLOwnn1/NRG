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
const ADMIN_EMAIL = "kazimlirecebelix@gmail.com";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write users or requests", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("subscription_requests").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      subscriptionStatus: "inactive",
      planId: "free",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create free profile, update displayName, and CANNOT self-activate subscription", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      subscriptionStatus: "inactive",
      planId: "free",
      billingProvider: "none",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Profile update works
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Updated",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Self-activation MUST fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      subscriptionStatus: "active",
      planId: "monthly_premium",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Creating directly as active MUST fail
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@example.com",
      displayName: "Bob",
      subscriptionStatus: "active",
      planId: "monthly_premium",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user read MUST fail
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  // Ghost field MUST fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isVerified: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Spoofed unverified admin email MUST fail
  const spoofDb = testEnv.authenticatedContext("spoof_1", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(
    spoofDb.collection("users").doc(ALICE_UID).update({
      subscriptionStatus: "active",
      planId: "monthly_premium",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Verified admin can activate subscription and approve pending request", async () => {
  const now = new Date(Date.now() - 5000);
  const future = new Date(Date.now() + 30 * 24 * 60 * 60 * 1000);

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      subscriptionStatus: "inactive",
      planId: "free",
      createdAt: now,
      updatedAt: now,
    })
  );

  // User creates pending request (cannot create approved)
  await assertFails(
    aliceDb.collection("subscription_requests").doc("req_bad").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      userName: "Alice",
      planId: "monthly_premium",
      amountAzn: 4.99,
      paymentReference: "PAY-123456",
      status: "approved",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("subscription_requests").doc("req_1").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      userName: "Alice",
      planId: "monthly_premium",
      amountAzn: 4.99,
      paymentReference: "PAY-123456",
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Scoped query works; unfiltered query fails for regular user
  await assertSucceeds(
    aliceDb.collection("subscription_requests").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("subscription_requests").get());

  // Owner cannot self-approve
  await assertFails(
    aliceDb.collection("subscription_requests").doc("req_1").update({
      status: "approved",
      reviewedBy: "alice@example.com",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Verified admin approves and activates user
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    adminDb.collection("subscription_requests").doc("req_1").update({
      status: "approved",
      reviewedBy: ADMIN_EMAIL,
      reviewNote: "Approved",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      subscriptionStatus: "active",
      planId: "monthly_premium",
      billingProvider: "manual_verified",
      subscriptionExpiresAt: future,
      lastActivatedBy: ADMIN_EMAIL,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Future createdAt/updatedAt timestamps are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const future = new Date(Date.now() + 60000);
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      subscriptionStatus: "inactive",
      planId: "free",
      createdAt: future,
      updatedAt: future,
    })
  );
});

test("Device binding enforces append-only maxDevices limit and admin-only reset/raise", async () => {
  const now = new Date(Date.now() - 5000);
  const dev1 = "a1b2c3d4e5f6a7b8c9d0e1f2a3b4c5d6";
  const dev2 = "f6e5d4c3b2a1f6e5d4c3b2a1f6e5d4c3";

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Owner cannot create profile with maxDevices > 1
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      subscriptionStatus: "inactive",
      planId: "free",
      maxDevices: 3,
      boundDeviceIds: [],
      boundDeviceLabels: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid create with default maxDevices = 1
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      subscriptionStatus: "inactive",
      planId: "free",
      maxDevices: 1,
      boundDeviceIds: [],
      boundDeviceLabels: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // First device binds successfully
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      boundDeviceIds: [dev1],
      boundDeviceLabels: ["Samsung SM-A546B"],
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Second device MUST fail when maxDevices is 1
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      boundDeviceIds: [dev1, dev2],
      boundDeviceLabels: ["Samsung SM-A546B", "Xiaomi MiBox"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Owner CANNOT replace existing device with another device
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      boundDeviceIds: [dev2],
      boundDeviceLabels: ["Xiaomi MiBox"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Owner CANNOT reset devices or raise maxDevices
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      boundDeviceIds: [],
      boundDeviceLabels: [],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      maxDevices: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin can raise limit to 2, allowing second device to bind
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      maxDevices: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      boundDeviceIds: [dev1, dev2],
      boundDeviceLabels: ["Samsung SM-A546B", "Xiaomi MiBox"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin can reset bound devices
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      boundDeviceIds: [],
      boundDeviceLabels: [],
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Public can read app_settings/global and channel_overrides; ONLY verified admin can write them", async () => {
  const now = new Date(Date.now() - 2000);
  const guestDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Admin publishes remote playlist settings
  await assertSucceeds(
    adminDb.collection("app_settings").doc("global").set({
      allChannelsFree: false,
      remotePlaylistUrl: "https://example.com/nrgstream.m3u",
      remotePlaylistVersion: 1,
      remotePlaylistLabel: "Server v1",
      updatedBy: ADMIN_EMAIL,
      updatedAt: now,
    })
  );

  // Guest can read global settings (needed on TV before login)
  await assertSucceeds(guestDb.collection("app_settings").doc("global").get());
  // Non-admin cannot overwrite remote playlist
  await assertFails(
    aliceDb.collection("app_settings").doc("global").set({
      allChannelsFree: true,
      remotePlaylistUrl: "https://evil.example/bad.m3u",
      remotePlaylistVersion: 2,
      updatedAt: now,
    })
  );
  // Invalid non-http URL rejected even for admin
  await assertFails(
    adminDb.collection("app_settings").doc("global").set({
      allChannelsFree: false,
      remotePlaylistUrl: "ftp://example.com/list.m3u",
      remotePlaylistVersion: 2,
      updatedAt: now,
    })
  );
  // Valid TV overscan safe margin (0..15) succeeds for admin
  await assertSucceeds(
    adminDb.collection("app_settings").doc("global").set({
      allChannelsFree: false,
      remotePlaylistUrl: "https://example.com/nrgstream.m3u",
      remotePlaylistVersion: 1,
      remotePlaylistLabel: "Server v1",
      tvOverscanPercent: 8,
      updatedBy: ADMIN_EMAIL,
      updatedAt: now,
    })
  );
  // Out-of-range TV overscan rejected even for admin
  await assertFails(
    adminDb.collection("app_settings").doc("global").set({
      allChannelsFree: false,
      tvOverscanPercent: 25,
      updatedAt: now,
    })
  );
  await assertFails(
    adminDb.collection("app_settings").doc("global").set({
      allChannelsFree: false,
      tvOverscanPercent: -2,
      updatedAt: now,
    })
  );

  // Admin creates channel override hotfix
  await assertSucceeds(
    adminDb.collection("channel_overrides").doc("kanal_7").set({
      channelName: "KANAL 7",
      streamUrl: "https://yurhnwtpys.turknet.ercdn.net/cvmbjbpmdx/kanal7/kanal7.m3u8",
      disabled: false,
      note: "Updated TurkNet CDN link",
      updatedBy: ADMIN_EMAIL,
      updatedAt: now,
    })
  );
  // Guest can read & list channel overrides
  await assertSucceeds(guestDb.collection("channel_overrides").get());
  // Regular user cannot create/update/delete overrides
  await assertFails(
    aliceDb.collection("channel_overrides").doc("kanal_7").delete()
  );
  // Non-disabled override without http(s) URL fails
  await assertFails(
    adminDb.collection("channel_overrides").doc("bad_ch").set({
      channelName: "BAD",
      streamUrl: "",
      disabled: false,
      updatedAt: now,
    })
  );
  // Disabled override with empty URL succeeds
  await assertSucceeds(
    adminDb.collection("channel_overrides").doc("dead_ch").set({
      channelName: "DEAD TV",
      streamUrl: "",
      disabled: true,
      updatedBy: ADMIN_EMAIL,
      updatedAt: now,
    })
  );
  // Admin can add a custom channel with optional metadata
  await assertSucceeds(
    adminDb.collection("channel_overrides").doc("custom_film_tv").set({
      channelName: "NRG Cinema HD",
      streamUrl: "https://example.com/cinema/index.m3u8",
      disabled: false,
      isNew: true,
      country: "Azərbaycan",
      category: "Film / Dizi",
      logoUrl: "https://example.com/logo.png",
      note: "Admin added",
      updatedBy: ADMIN_EMAIL,
      updatedAt: now,
    })
  );
  // Non-admin cannot add custom channel
  await assertFails(
    aliceDb.collection("channel_overrides").doc("evil_tv").set({
      channelName: "Evil TV",
      streamUrl: "https://example.com/evil.m3u8",
      disabled: false,
      isNew: true,
      country: "Azərbaycan",
      updatedAt: now,
    })
  );
  // Invalid logoUrl protocol rejected
  await assertFails(
    adminDb.collection("channel_overrides").doc("bad_logo_tv").set({
      channelName: "Bad Logo TV",
      streamUrl: "https://example.com/ok.m3u8",
      disabled: false,
      isNew: true,
      logoUrl: "ftp://example.com/logo.png",
      updatedAt: now,
    })
  );
  // Admin can delete override
  await assertSucceeds(
    adminDb.collection("channel_overrides").doc("dead_ch").delete()
  );
  await assertSucceeds(
    adminDb.collection("channel_overrides").doc("custom_film_tv").delete()
  );
});

test("Per-TV display configs allow target get, signed-in self-register at 0%, and admin-only overscanPercent", async () => {
  const now = new Date(Date.now() - 2000);
  const tvId = "a1b2c3d4e5f6a7b8c9d0e1f2a3b4c5d6";
  const guestDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Signed-in TV cannot self-register with non-zero overscanPercent
  await assertFails(
    aliceDb.collection("tv_display_configs").doc(tvId).set({
      deviceId: tvId,
      label: "SRT Box (TV)",
      ownerEmail: "alice@example.com",
      overscanPercent: 10,
      updatedAt: now,
    })
  );
  // Signed-in TV can self-register at 0%
  await assertSucceeds(
    aliceDb.collection("tv_display_configs").doc(tvId).set({
      deviceId: tvId,
      label: "SRT Box (TV)",
      ownerEmail: "alice@example.com",
      overscanPercent: 0,
      updatedAt: now,
    })
  );
  // Target TV can get its own doc without auth; cannot list all TVs
  await assertSucceeds(guestDb.collection("tv_display_configs").doc(tvId).get());
  await assertFails(guestDb.collection("tv_display_configs").get());
  await assertFails(aliceDb.collection("tv_display_configs").get());
  // Non-admin cannot change overscanPercent
  await assertFails(
    aliceDb.collection("tv_display_configs").doc(tvId).update({
      overscanPercent: 12,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Admin can list and update separate 4-edge overscan (0..20 each edge)
  await assertSucceeds(adminDb.collection("tv_display_configs").get());
  await assertSucceeds(
    adminDb.collection("tv_display_configs").doc(tvId).update({
      overscanPercent: 12,
      overscanHorizontalPercent: 10,
      overscanVerticalPercent: 8,
      overscanLeftPercent: 6,
      overscanRightPercent: 4,
      overscanTopPercent: 5,
      overscanBottomPercent: 3,
      updatedBy: ADMIN_EMAIL,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Out-of-range single edge (>20) rejected even for admin
  await assertFails(
    adminDb.collection("tv_display_configs").doc(tvId).update({
      overscanPercent: 22,
      overscanLeftPercent: 22,
      updatedBy: ADMIN_EMAIL,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  // Admin can delete
  await assertSucceeds(adminDb.collection("tv_display_configs").doc(tvId).delete());
});


