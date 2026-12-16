// Security rules tests for PollVoteApp.
// Run with `npm test` (starts the Firestore emulator, runs these tests, shuts it down).

import { readFileSync } from 'node:fs';
import { after, before, beforeEach, describe, test } from 'node:test';
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from '@firebase/rules-unit-testing';
import {
  Timestamp,
  collection,
  deleteDoc,
  doc,
  getDoc,
  getDocs,
  increment,
  query,
  runTransaction,
  serverTimestamp,
  setDoc,
  updateDoc,
  where,
  writeBatch,
} from 'firebase/firestore';

const ALICE = 'alice'; // poll creator
const BOB = 'bob'; // voter
const EVE = 'eve'; // someone without access

let env;

before(async () => {
  env = await initializeTestEnvironment({
    projectId: 'demo-pollvote',
    firestore: { rules: readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8') },
  });
});

after(async () => {
  await env.cleanup();
});

beforeEach(async () => {
  await env.clearFirestore();
});

const db = (uid) => (uid ? env.authenticatedContext(uid).firestore() : env.unauthenticatedContext().firestore());

/** Poll data as the Android app writes it. */
function newPollData(uid, overrides = {}) {
  return {
    title: 'Best language?',
    description: '',
    category: 'technology',
    options: [
      { id: 'o1', text: 'Kotlin' },
      { id: 'o2', text: 'Java' },
    ],
    voteCounts: { o1: 0, o2: 0 },
    totalVotes: 0,
    creatorId: uid,
    creatorName: 'Alice',
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    expiresAt: null,
    closed: false,
    visibility: 'public',
    ...overrides,
  };
}

/** Seeds a poll directly (bypassing rules), optionally with a secret access code. */
async function seedPoll(id, overrides = {}, accessCode = null) {
  await env.withSecurityRulesDisabled(async (ctx) => {
    const fs = ctx.firestore();
    await setDoc(doc(fs, 'polls', id), {
      ...newPollData(ALICE),
      createdAt: Timestamp.now(),
      updatedAt: Timestamp.now(),
      ...overrides,
    });
    if (accessCode) await setDoc(doc(fs, 'polls', id, 'secrets', 'access'), { code: accessCode });
  });
}

/** The exact batch the app's FirestoreVoteRepository writes. */
function voteBatch(fs, pollId, uid, optionId, { counterDelta = 1, totalDelta = 1, skipCounters = false } = {}) {
  const batch = writeBatch(fs);
  batch.set(doc(fs, 'polls', pollId, 'votes', uid), { optionId, createdAt: serverTimestamp() });
  if (!skipCounters) {
    batch.update(doc(fs, 'polls', pollId), {
      [`voteCounts.${optionId}`]: increment(counterDelta),
      totalVotes: increment(totalDelta),
    });
  }
  batch.set(doc(fs, 'users', uid, 'participations', pollId), {
    pollTitle: 'Best language?',
    optionId,
    optionText: 'Kotlin',
    votedAt: serverTimestamp(),
  });
  return batch;
}

describe('users', () => {
  test('a user can create and read their own profile', async () => {
    const fs = db(ALICE);
    await assertSucceeds(
      setDoc(doc(fs, 'users', ALICE), {
        displayName: 'Alice',
        email: 'alice@example.com',
        bio: '',
        createdAt: serverTimestamp(),
      }),
    );
    await assertSucceeds(getDoc(doc(fs, 'users', ALICE)));
  });

  test("profiles (and emails) are private to their owner", async () => {
    await env.withSecurityRulesDisabled((ctx) =>
      setDoc(doc(ctx.firestore(), 'users', ALICE), { displayName: 'Alice', email: 'a@x.com', bio: '' }),
    );
    await assertFails(getDoc(doc(db(BOB), 'users', ALICE)));
    await assertFails(getDoc(doc(db(null), 'users', ALICE)));
  });

  test('a user can edit name and bio but not email, and not other users', async () => {
    await env.withSecurityRulesDisabled((ctx) =>
      setDoc(doc(ctx.firestore(), 'users', ALICE), { displayName: 'Alice', email: 'a@x.com', bio: '' }),
    );
    await assertSucceeds(updateDoc(doc(db(ALICE), 'users', ALICE), { displayName: 'Alice B', bio: 'Hi' }));
    await assertFails(updateDoc(doc(db(ALICE), 'users', ALICE), { email: 'evil@x.com' }));
    await assertFails(updateDoc(doc(db(BOB), 'users', ALICE), { bio: 'hacked' }));
  });
});

describe('poll creation', () => {
  test('signed-in users can create a valid public poll', async () => {
    await assertSucceeds(setDoc(doc(db(ALICE), 'polls', 'p1'), newPollData(ALICE)));
  });

  test('signed-out users cannot create polls', async () => {
    await assertFails(setDoc(doc(db(null), 'polls', 'p1'), newPollData(ALICE)));
  });

  test('cannot create a poll on behalf of someone else', async () => {
    await assertFails(setDoc(doc(db(EVE), 'polls', 'p1'), newPollData(ALICE)));
  });

  test('cannot create a poll with pre-filled votes', async () => {
    await assertFails(
      setDoc(doc(db(ALICE), 'polls', 'p1'), newPollData(ALICE, { voteCounts: { o1: 50, o2: 0 }, totalVotes: 50 })),
    );
  });

  test('a poll needs at least two options', async () => {
    await assertFails(
      setDoc(
        doc(db(ALICE), 'polls', 'p1'),
        newPollData(ALICE, { options: [{ id: 'o1', text: 'Only' }], voteCounts: { o1: 0 } }),
      ),
    );
  });

  test('title length and category are validated', async () => {
    await assertFails(setDoc(doc(db(ALICE), 'polls', 'p1'), newPollData(ALICE, { title: 'ab' })));
    await assertFails(setDoc(doc(db(ALICE), 'polls', 'p2'), newPollData(ALICE, { category: 'nope' })));
  });

  test('expiry must be in the future', async () => {
    const past = Timestamp.fromMillis(Date.now() - 60_000);
    const future = Timestamp.fromMillis(Date.now() + 3_600_000);
    await assertFails(setDoc(doc(db(ALICE), 'polls', 'p1'), newPollData(ALICE, { expiresAt: past })));
    await assertSucceeds(setDoc(doc(db(ALICE), 'polls', 'p2'), newPollData(ALICE, { expiresAt: future })));
  });

  test('a private poll must be created together with its access code', async () => {
    const fs = db(ALICE);
    await assertFails(setDoc(doc(fs, 'polls', 'p1'), newPollData(ALICE, { visibility: 'private' })));

    const batch = writeBatch(fs);
    batch.set(doc(fs, 'polls', 'p2'), newPollData(ALICE, { visibility: 'private' }));
    batch.set(doc(fs, 'polls', 'p2', 'secrets', 'access'), { code: 'ABC234' });
    await assertSucceeds(batch.commit());
  });

  test("cannot attach a secret to someone else's existing poll", async () => {
    await seedPoll('p1');
    await assertFails(setDoc(doc(db(EVE), 'polls', 'p1', 'secrets', 'access'), { code: 'EVE234' }));
  });
});

describe('poll visibility', () => {
  test('any signed-in user can read a public poll; signed-out users cannot', async () => {
    await seedPoll('p1');
    await assertSucceeds(getDoc(doc(db(BOB), 'polls', 'p1')));
    await assertFails(getDoc(doc(db(null), 'polls', 'p1')));
  });

  test('a private poll is hidden from users without access', async () => {
    await seedPoll('p1', { visibility: 'private' }, 'ABC234');
    await assertSucceeds(getDoc(doc(db(ALICE), 'polls', 'p1')));
    await assertFails(getDoc(doc(db(EVE), 'polls', 'p1')));
  });

  test('querying public polls is allowed; querying all polls is not', async () => {
    await seedPoll('p1');
    const fs = db(BOB);
    await assertSucceeds(getDocs(query(collection(fs, 'polls'), where('visibility', '==', 'public'))));
    await assertSucceeds(getDocs(query(collection(fs, 'polls'), where('creatorId', '==', BOB))));
    await assertFails(getDocs(collection(fs, 'polls')));
    await assertFails(getDocs(query(collection(fs, 'polls'), where('creatorId', '==', ALICE))));
  });

  test('joining with the correct code grants access; a wrong code is rejected', async () => {
    await seedPoll('p1', { visibility: 'private' }, 'ABC234');
    const eve = db(EVE);
    await assertFails(setDoc(doc(eve, 'polls', 'p1', 'members', EVE), { code: 'WRONG2', joinedAt: serverTimestamp() }));
    await assertFails(getDoc(doc(eve, 'polls', 'p1')));

    const bob = db(BOB);
    await assertSucceeds(setDoc(doc(bob, 'polls', 'p1', 'members', BOB), { code: 'ABC234', joinedAt: serverTimestamp() }));
    await assertSucceeds(getDoc(doc(bob, 'polls', 'p1')));
  });

  test('only the creator can read the access code', async () => {
    await seedPoll('p1', { visibility: 'private' }, 'ABC234');
    await assertSucceeds(getDoc(doc(db(ALICE), 'polls', 'p1', 'secrets', 'access')));
    await assertFails(getDoc(doc(db(EVE), 'polls', 'p1', 'secrets', 'access')));
  });

  test('cannot add someone else as a member', async () => {
    await seedPoll('p1', { visibility: 'private' }, 'ABC234');
    await assertFails(
      setDoc(doc(db(BOB), 'polls', 'p1', 'members', EVE), { code: 'ABC234', joinedAt: serverTimestamp() }),
    );
  });
});

describe('voting', () => {
  test('a user can vote once with the app\'s transaction', async () => {
    await seedPoll('p1');
    const fs = db(BOB);
    await assertSucceeds(
      runTransaction(fs, async (tx) => {
        const voteRef = doc(fs, 'polls', 'p1', 'votes', BOB);
        await tx.get(doc(fs, 'polls', 'p1'));
        await tx.get(voteRef);
        tx.set(voteRef, { optionId: 'o1', createdAt: serverTimestamp() });
        tx.update(doc(fs, 'polls', 'p1'), { 'voteCounts.o1': increment(1), totalVotes: increment(1) });
        tx.set(doc(fs, 'users', BOB, 'participations', 'p1'), {
          pollTitle: 'Best language?', optionId: 'o1', optionText: 'Kotlin', votedAt: serverTimestamp(),
        });
      }),
    );
    const poll = (await getDoc(doc(fs, 'polls', 'p1'))).data();
    if (poll.totalVotes !== 1 || poll.voteCounts.o1 !== 1) throw new Error('counters not updated');
  });

  test('a second vote by the same user is rejected', async () => {
    await seedPoll('p1');
    const fs = db(BOB);
    await assertSucceeds(voteBatch(fs, 'p1', BOB, 'o1').commit());
    await assertFails(voteBatch(fs, 'p1', BOB, 'o2').commit());
  });

  test('concurrent duplicate votes: only one succeeds', async () => {
    await seedPoll('p1');
    const fs1 = db(BOB);
    const fs2 = env.authenticatedContext(BOB).firestore();
    const results = await Promise.allSettled([
      voteBatch(fs1, 'p1', BOB, 'o1').commit(),
      voteBatch(fs2, 'p1', BOB, 'o2').commit(),
    ]);
    const succeeded = results.filter((r) => r.status === 'fulfilled').length;
    if (succeeded !== 1) throw new Error(`expected exactly one vote to succeed, got ${succeeded}`);

    let poll;
    await env.withSecurityRulesDisabled(async (ctx) => {
      poll = (await getDoc(doc(ctx.firestore(), 'polls', 'p1'))).data();
    });
    if (poll.totalVotes !== 1) throw new Error(`expected totalVotes 1, got ${poll.totalVotes}`);
  });

  test('votes cannot be changed or deleted', async () => {
    await seedPoll('p1');
    const fs = db(BOB);
    await voteBatch(fs, 'p1', BOB, 'o1').commit();
    await assertFails(updateDoc(doc(fs, 'polls', 'p1', 'votes', BOB), { optionId: 'o2' }));
    await assertFails(deleteDoc(doc(fs, 'polls', 'p1', 'votes', BOB)));
  });

  test('a vote without the counter update is rejected', async () => {
    await seedPoll('p1');
    await assertFails(voteBatch(db(BOB), 'p1', BOB, 'o1', { skipCounters: true }).commit());
  });

  test('counters cannot be inflated', async () => {
    await seedPoll('p1');
    await assertFails(voteBatch(db(BOB), 'p1', BOB, 'o1', { counterDelta: 10, totalDelta: 10 }).commit());
    await assertFails(
      updateDoc(doc(db(BOB), 'polls', 'p1'), { 'voteCounts.o1': increment(1), totalVotes: increment(1) }),
    );
  });

  test('cannot vote for a non-existent option', async () => {
    await seedPoll('p1');
    await assertFails(voteBatch(db(BOB), 'p1', BOB, 'o9').commit());
  });

  test('cannot vote as another user', async () => {
    await seedPoll('p1');
    await assertFails(voteBatch(db(EVE), 'p1', BOB, 'o1').commit());
  });

  test('cannot vote on a closed poll', async () => {
    await seedPoll('p1', { closed: true });
    await assertFails(voteBatch(db(BOB), 'p1', BOB, 'o1').commit());
  });

  test('cannot vote on an expired poll', async () => {
    await seedPoll('p1', { expiresAt: Timestamp.fromMillis(Date.now() - 1000) });
    await assertFails(voteBatch(db(BOB), 'p1', BOB, 'o1').commit());
  });

  test('can vote on a poll whose expiry is in the future', async () => {
    await seedPoll('p1', { expiresAt: Timestamp.fromMillis(Date.now() + 3_600_000) });
    await assertSucceeds(voteBatch(db(BOB), 'p1', BOB, 'o1').commit());
  });

  test('private polls: only members can vote', async () => {
    await seedPoll('p1', { visibility: 'private' }, 'ABC234');
    await assertFails(voteBatch(db(EVE), 'p1', EVE, 'o1').commit());

    const bob = db(BOB);
    await setDoc(doc(bob, 'polls', 'p1', 'members', BOB), { code: 'ABC234', joinedAt: serverTimestamp() });
    await assertSucceeds(voteBatch(bob, 'p1', BOB, 'o1').commit());
  });

  test('votes are private to the voter', async () => {
    await seedPoll('p1');
    await voteBatch(db(BOB), 'p1', BOB, 'o1').commit();
    await assertSucceeds(getDoc(doc(db(BOB), 'polls', 'p1', 'votes', BOB)));
    await assertFails(getDoc(doc(db(ALICE), 'polls', 'p1', 'votes', BOB)));
    await assertFails(getDocs(collection(db(ALICE), 'polls', 'p1', 'votes')));
  });

  test('participation records cannot be forged without a vote', async () => {
    await seedPoll('p1');
    await assertFails(
      setDoc(doc(db(BOB), 'users', BOB, 'participations', 'p1'), {
        pollTitle: 'x', optionId: 'o1', optionText: 'x', votedAt: serverTimestamp(),
      }),
    );
  });
});

describe('poll management', () => {
  test('the creator can edit descriptive fields', async () => {
    await seedPoll('p1');
    await assertSucceeds(
      updateDoc(doc(db(ALICE), 'polls', 'p1'), {
        title: 'Best programming language?',
        description: 'Pick one',
        category: 'education',
        expiresAt: Timestamp.fromMillis(Date.now() + 3_600_000),
        updatedAt: serverTimestamp(),
      }),
    );
  });

  test('the creator cannot change options, counters or visibility', async () => {
    await seedPoll('p1', { voteCounts: { o1: 3, o2: 1 }, totalVotes: 4 });
    const fs = db(ALICE);
    await assertFails(
      updateDoc(doc(fs, 'polls', 'p1'), { options: [{ id: 'o1', text: 'A' }, { id: 'o2', text: 'B' }], updatedAt: serverTimestamp() }),
    );
    await assertFails(updateDoc(doc(fs, 'polls', 'p1'), { 'voteCounts.o2': 10, updatedAt: serverTimestamp() }));
    await assertFails(updateDoc(doc(fs, 'polls', 'p1'), { visibility: 'private', updatedAt: serverTimestamp() }));
  });

  test("other users cannot edit, close or delete someone's poll", async () => {
    await seedPoll('p1');
    const fs = db(EVE);
    await assertFails(updateDoc(doc(fs, 'polls', 'p1'), { title: 'Hacked poll', updatedAt: serverTimestamp() }));
    await assertFails(updateDoc(doc(fs, 'polls', 'p1'), { closed: true, updatedAt: serverTimestamp() }));
    await assertFails(deleteDoc(doc(fs, 'polls', 'p1')));
  });

  test('the creator can close a poll, and closed polls are final', async () => {
    await seedPoll('p1');
    const fs = db(ALICE);
    await assertSucceeds(updateDoc(doc(fs, 'polls', 'p1'), { closed: true, updatedAt: serverTimestamp() }));
    await assertFails(updateDoc(doc(fs, 'polls', 'p1'), { closed: false, updatedAt: serverTimestamp() }));
    await assertFails(updateDoc(doc(fs, 'polls', 'p1'), { title: 'New title', updatedAt: serverTimestamp() }));
  });

  test('the creator can delete a poll along with its secret and members', async () => {
    await seedPoll('p1', { visibility: 'private' }, 'ABC234');
    await setDoc(doc(db(BOB), 'polls', 'p1', 'members', BOB), { code: 'ABC234', joinedAt: serverTimestamp() });

    const fs = db(ALICE);
    await assertSucceeds(getDocs(collection(fs, 'polls', 'p1', 'members')));
    const batch = writeBatch(fs);
    batch.delete(doc(fs, 'polls', 'p1', 'members', BOB));
    batch.delete(doc(fs, 'polls', 'p1', 'secrets', 'access'));
    batch.delete(doc(fs, 'polls', 'p1'));
    await assertSucceeds(batch.commit());
  });

  test('a deleted poll reads as missing rather than denied', async () => {
    await assertSucceeds(getDoc(doc(db(BOB), 'polls', 'does-not-exist')));
  });
});
