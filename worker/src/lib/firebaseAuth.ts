import { Auth, WorkersKVStoreSingle } from 'firebase-auth-cloudflare-workers';
import { FirestoreRepository, getFirestoreRepo } from './FirestoreRepository';
import { Env } from './Env';

let firestoreRepo: FirestoreRepository | null = null;
export async function firebaseAuth(request: Request, env: Env) {
	const t1 = Date.now();
	firestoreRepo = await getFirestoreRepo(env, firestoreRepo);
	const t2 = Date.now();
	const authHeader = request.headers.get('Authorization') || '';
	const match = authHeader.match(/^Bearer (.+)$/);
	if (!match) {
		return new Response('Missing bearer token', { status: 401 });
	}
	const idToken = match[1];

	const keyStore = WorkersKVStoreSingle.getOrInitialize(
		'PUBLIC_JWK_CACHE',
		env.PUBLIC_JWK_CACHE_KV,
	);

	const auth = Auth.getOrInitialize(env.FIREBASE_PROJECT_ID, keyStore);

	let verifiedToken;
	try {
		verifiedToken = await auth.verifyIdToken(idToken);

		// eslint-disable-next-line @typescript-eslint/no-unused-vars
	} catch (e) {
		return new Response('Invalid or expired token', { status: 401 });
	}

	const t3 = Date.now();

	const uid = verifiedToken.uid;
	const userMapping = await firestoreRepo.getSchoolMapping(uid);

	if (userMapping == null) {
		console.error(`No user mapping ${userMapping}`);
		return new Response('Not authorized', { status: 403 });
	}
	const t4 = Date.now();
	console.log(
		`[FUNC] FirestoreRepo init: ${t2 - t1}ms | Verify token: ${t3 - t2}ms | Get user mapping: ${t4 - t3}ms`,
	);
	console.log(`UID AUTHORIZED: ${uid} | SCHOOL ID: ${userMapping.schoolId}`);

	return { uid, schoolId: userMapping.schoolId, role: userMapping.role };
}

//Bug: Spammable lock
