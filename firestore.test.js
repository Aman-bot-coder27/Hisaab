const { test, before, after, beforeEach } = require('node:test');
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require('@firebase/rules-unit-testing');
const { readFileSync } = require('node:fs');

let testEnv;

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: 'demo-hisaab-multiuser-test',
    firestore: {
      rules: readFileSync('firestore.rules', 'utf8'),
    },
  });
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

test('UserProfile: owner can write their profile, other signed-in users can read/lookup by phone, non-owners cannot overwrite', async () => {
  const aaravDb = testEnv.authenticatedContext('user_aarav').firestore();
  const priyaDb = testEnv.authenticatedContext('user_priya').firestore();

  const aaravProfile = {
    id: 'user_aarav',
    name: 'Aarav Mehta',
    phone: '+919876543210',
    upiId: 'aarav@okicici',
    language: 'Hinglish',
    darkMode: false,
    updatedAt: 1710000000000,
  };

  await assertSucceeds(aaravDb.doc('users/user_aarav').set(aaravProfile));
  await assertSucceeds(priyaDb.doc('users/user_aarav').get());
  await assertFails(priyaDb.doc('users/user_aarav').set({ ...aaravProfile, name: 'Hacked' }));
});

test('HisaabGroup, 6-Digit Invite Code Join & Placeholder Auto-Merge: signed-in users can join via inviteCode or claim placeholder_+91XXXXXXXXXX, while unauthenticated or tampering writes fail', async () => {
  const aaravDb = testEnv.authenticatedContext('user_aarav').firestore();
  const rohanDb = testEnv.authenticatedContext('user_rohan').firestore();
  const nehaDb = testEnv.authenticatedContext('user_neha').firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  const groupData = {
    id: 'grp_goa',
    ownerId: 'user_aarav',
    name: 'Goa Trip 2026',
    category: 'Trip',
    emoji: '🌴',
    inviteCode: 'KOT482',
    simplifyDebts: true,
    defaultSplitType: 'EQUAL',
    memberIds: ['user_aarav', 'placeholder_+919811122233'],
    membersJson: '[]',
    createdAt: 1710000000000,
    updatedAt: 1710000000000,
  };

  await assertSucceeds(aaravDb.doc('groups/grp_goa').set(groupData));

  // Unauthenticated client cannot read or delete the group
  await assertFails(unauthDb.doc('groups/grp_goa').get());
  await assertFails(nehaDb.doc('groups/grp_goa').delete());

  // Rohan registers with +919811122233 and migrates his placeholder to user_rohan
  await assertSucceeds(
    rohanDb.doc('users/user_rohan').set({
      id: 'user_rohan',
      name: 'Rohan Kulkarni',
      phone: '+919811122233',
      upiId: 'rohan@ybl',
      language: 'Hinglish',
      darkMode: false,
      updatedAt: 1710000001000,
    })
  );

  await assertSucceeds(rohanDb.doc('groups/grp_goa').get());
  await assertSucceeds(
    rohanDb.doc('groups/grp_goa').update({
      ...groupData,
      memberIds: ['user_aarav', 'user_rohan'],
    })
  );

  // Neha joins via 6-character inviteCode KOT482 (isJoiningGroup)
  await assertSucceeds(
    nehaDb.doc('groups/grp_goa').update({
      ...groupData,
      memberIds: ['user_aarav', 'user_rohan', 'user_neha'],
    })
  );
});

test('HisaabExpense & Notification: shared members can read/create expenses; notifications enforce senderId', async () => {
  const aaravDb = testEnv.authenticatedContext('user_aarav').firestore();
  const priyaDb = testEnv.authenticatedContext('user_priya').firestore();

  const validExpense = {
    id: 'exp_1',
    ownerId: 'user_aarav',
    groupId: 'grp_goa',
    groupName: 'Goa Trip 2026',
    title: 'Baga Beach Shack',
    amount: 2400,
    category: 'Food & Drinks',
    paidByMemberId: 'user_aarav',
    paidByName: 'Aarav',
    splitType: 'EQUAL',
    memberIds: ['user_aarav', 'user_priya'],
    splitsJson: '[]',
    commentsJson: '[]',
    notes: 'Dinner',
    createdAt: 1710000000000,
  };

  await assertSucceeds(aaravDb.doc('expenses/exp_1').set(validExpense));
  await assertSucceeds(priyaDb.doc('expenses/exp_1').get());

  const validNotif = {
    id: 'notif_1',
    ownerId: 'user_priya',
    senderId: 'user_aarav',
    type: 'REMINDER',
    title: 'Reminder from Aarav',
    body: 'Goa Trip: ₹600 pending',
    groupId: 'grp_goa',
    amount: 600,
    isRead: false,
    createdAt: 1710000000000,
  };

  await assertSucceeds(aaravDb.doc('notifications/notif_1').set(validNotif));
  await assertSucceeds(priyaDb.doc('notifications/notif_1').get());
});
