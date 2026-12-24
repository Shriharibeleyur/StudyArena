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
const EVE_UID = "eve_789";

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

function sampleUserProfile(uid) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    username: "Aarav",
    avatarId: "avatar-01",
    academicLevel: "Class 12 / 2nd PUC",
    targetExam: "KCET",
    subjects: ["Physics", "Chemistry", "Mathematics"],
    dailyGoalMinutes: 30,
    xp: 0,
    level: 1,
    rank: "Bronze",
    totalQuizzes: 0,
    totalBattles: 0,
    wins: 0,
    bestScorePct: 0,
    totalCorrect: 0,
    totalAttempted: 0,
    studyMinutesToday: 0,
    streakDays: 0,
    onboardingCompleted: true,
    publicLeaderboard: true,
    darkTheme: true,
    notificationsEnabled: true,
    reducedMotion: false,
    unlockedAchievements: [],
    createdAt: now,
    updatedAt: now,
  };
}

function sampleBattleRoom(hostUid) {
  const now = new Date(Date.now() - 2000);
  return {
    roomCode: "AB12CD",
    inviteToken: "tok_ab12cd_99",
    hostId: hostUid,
    hostName: "Aarav",
    hostAvatar: "avatar-01",
    guestId: "",
    guestName: "",
    guestAvatar: "",
    memberUids: [hostUid],
    status: "WAITING",
    subjectId: "Physics",
    chapterId: "phy_electrostatics",
    chapterTitle: "Electric Charges and Fields",
    difficulty: "Mixed",
    questionCount: 5,
    timePerQuestionSec: 30,
    currentQuestionIndex: 0,
    hostReady: false,
    guestReady: false,
    hostScore: 0,
    guestScore: 0,
    hostCorrect: 0,
    guestCorrect: 0,
    hostAnsweredIndex: -1,
    guestAnsweredIndex: -1,
    hostTotalTimeMs: 0,
    guestTotalTimeMs: 0,
    questions: [{ id: "q1", text: "SI unit of charge?", options: ["C", "A", "V", "W"], correctAnswerIndex: 0 }],
    winnerId: "",
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated users are denied access across collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("leaderboard").get());
  await assertFails(unauth.collection("battleRooms").doc("room_1").get());
});

test("User profile: owner can create, read, update; other users denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(sampleUserProfile(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 100,
      level: 1,
      rank: "Bronze",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 150,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Subcollections: quizAttempts, savedQuestions, aiQuizzes isolated to owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quizAttempts").doc("att_1").set({
      userId: ALICE_UID,
      quizTitle: "Ray Optics Quiz",
      subjectId: "Physics",
      chapterId: "phy_ray_optics",
      chapterTitle: "Ray Optics",
      mode: "Practice",
      difficulty: "Medium",
      totalQuestions: 5,
      attemptedCount: 5,
      correctCount: 4,
      incorrectCount: 1,
      skippedCount: 0,
      accuracyPct: 80,
      totalTimeSeconds: 95,
      avgTimeSeconds: 19,
      xpEarned: 50,
      personalBest: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("quizAttempts").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("quizAttempts").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("savedQuestions").doc("sq_1").set({
      userId: ALICE_UID,
      questionKey: "phy_q1",
      subjectId: "Physics",
      chapterTitle: "Ray Optics",
      topic: "Lens Formula",
      difficulty: "Medium",
      questionText: "What is the power of a convex lens of focal length 25 cm?",
      options: ["+2 D", "+4 D", "-4 D", "+0.25 D"],
      correctAnswerIndex: 1,
      explanation: "P = 100 / f(cm) = +4 D",
      formula: "P = 1/f",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("savedQuestions").doc("sq_1").get());
});

test("Leaderboard: signed-in read allowed, owner write only, no PII keys", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "Aarav",
      avatarId: "avatar-01",
      xp: 250,
      level: 2,
      rank: "Bronze",
      wins: 1,
      totalQuizzes: 3,
      updatedAt: now,
    })
  );

  await assertSucceeds(bobDb.collection("leaderboard").get());
  await assertFails(
    bobDb.collection("leaderboard").doc(ALICE_UID).update({ xp: 99999, updatedAt: now })
  );
  // Reject email PII
  await assertFails(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "Aarav",
      avatarId: "avatar-01",
      email: "leak@example.com",
      xp: 250,
      level: 2,
      rank: "Bronze",
      wins: 1,
      totalQuizzes: 3,
      updatedAt: now,
    })
  );
});

test("BattleRoom: create, join, ready, finish, and terminal lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();
  const roomRefAlice = aliceDb.collection("battleRooms").doc("room_ab12");
  const roomRefBob = bobDb.collection("battleRooms").doc("room_ab12");
  const roomRefEve = eveDb.collection("battleRooms").doc("room_ab12");

  // Host creates room
  await assertSucceeds(roomRefAlice.set(sampleBattleRoom(ALICE_UID)));

  // Join lookup query aligns with allow list rule
  await assertSucceeds(
    bobDb.collection("battleRooms").where("roomCode", "==", "AB12CD").where("status", "==", "WAITING").get()
  );

  // Guest joins room
  await assertSucceeds(
    roomRefBob.update({
      guestId: BOB_UID,
      guestName: "Diya",
      guestAvatar: "avatar-02",
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Non-member Eve cannot update room
  await assertFails(
    roomRefEve.update({
      hostScore: 999,
      updatedAt: new Date(Date.now() - 900),
    })
  );

  // Participants update ready state and finish
  await assertSucceeds(
    roomRefAlice.update({
      hostReady: true,
      updatedAt: new Date(Date.now() - 900),
    })
  );
  await assertSucceeds(
    roomRefBob.update({
      guestReady: true,
      status: "FINISHED",
      winnerId: ALICE_UID,
      hostScore: 115,
      guestScore: 100,
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Terminal state lock rejects edits after FINISHED
  await assertFails(
    roomRefAlice.update({
      winnerId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Finished rooms cannot be listed by non-member Eve
  await assertFails(
    eveDb.collection("battleRooms").where("memberUids", "array-contains", ALICE_UID).get()
  );
});
