import { Env } from './lib/Env';
import { firebaseAuth } from './lib/firebaseAuth';
import {
	firestoreFields,
	FirestoreRepository,
	getFirestoreRepo,
} from './lib/FirestoreRepository';
import { getGoogleRepo, GoogleRepository } from './lib/GoogleRepository';
import { sendFcmMessage } from './lib/sendFcmMessage';
import { isFromSchool, isTriggerRequestBody } from './lib/validation';

let googleRepo: GoogleRepository | null = null;
let firestoreRepo: FirestoreRepository | null = null;

export default {
	async fetch(
		request: Request,
		env: Env,
		_ctx: ExecutionContext,
	): Promise<Response> {
		const t0 = Date.now();
		if (request.method != 'POST') {
			return new Response('Method not allowed', { status: 405 });
		}
		/**---- Authentication check ----- */
		const authResult = await firebaseAuth(request, env);
		if (authResult instanceof Response) {
			return authResult;
		}

		const body = (await request.json()) as unknown;
		if (!isTriggerRequestBody(body)) {
			return new Response('Invalid request body', { status: 400 });
		}

		const verifiedUid = authResult.uid;

		/**
		 * School and role scoped Authorization check
		 */

		//TODO: Refactor to one class
		const schoolID = authResult.schoolId;
		const role = authResult.role;

		if (!isFromSchool(body.schoolId, schoolID))
			return new Response('Inconsistent school ID', { status: 400 });
		if (schoolID !== body.schoolId) {
			console.error(`School Id inconsistent ${schoolID} != ${body.schoolId}`);
			return new Response('Inconsistent school ID', { status: 400 });
		}
		if (role !== firestoreFields.ROLES.TEACHER) {
			console.error(
				`${role} !== ${firestoreFields.ROLES.TEACHER} Role cannot trigger lockdown`,
			);
			return new Response(`${role} Role cannot trigger lockdown`, {
				status: 403,
			});
		}
		const t1 = Date.now();

		/**
		 * ------- Sending to recipients --------
		 */

		googleRepo = await getGoogleRepo(env, googleRepo);
		const GOOGLE_OAUTH_TOKEN = await googleRepo.getCached_FCMToken();
		const t2 = Date.now();

		/* get recipient tokens */
		firestoreRepo = await getFirestoreRepo(env, firestoreRepo);
		const recipients = await firestoreRepo?.getAllFcmTokens(schoolID);
		const t3 = Date.now();

		if (recipients == null) {
			return new Response('Failed to resolve recipients', { status: 500 });
		}

		const results = await Promise.allSettled(
			recipients.map((recipient) =>
				recipient == null
					? Promise.resolve(false)
					: sendFcmMessage(
							env,
							GOOGLE_OAUTH_TOKEN,
							recipient,
							verifiedUid,
							body,
						),
			),
		);
		const t4 = Date.now();

		console.log(
			`[TOTAL] auth: ${t1 - t0}ms | token: ${t2 - t1}ms | Recipients Lookup: ${t3 - t2}ms | Send FCM ${t4 - t3}`,
		);

		const failures = results.filter(
			(r) => r.status === 'rejected' || r.value === false,
		);

		if (failures.length === recipients.length) {
			// everyone failed — genuinely bad, worth a hard error
			return new Response(
				'Alert verified but FCM send failed for all recipients',
				{ status: 502 },
			);
		} else if (failures.length > 0) {
			// partial failure — still got the alert out to some people
			console.warn(`${failures.length} of ${recipients.length} sends failed`);
		}

		return new Response('Alert received', { status: 200 });
	},
};
