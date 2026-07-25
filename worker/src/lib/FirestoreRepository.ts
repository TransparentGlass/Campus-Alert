import { Env } from './Env';
import { getGoogleAccessToken } from './GoogleRepository';
export async function getFirestoreRepo(
	env: Env,
	firestoreRepoInstance: FirestoreRepository | null,
) {
	if (!firestoreRepoInstance) {
		firestoreRepoInstance = await FirestoreRepository.create(env);
	} else {
		await firestoreRepoInstance.ensureFreshToken();
	}
	return firestoreRepoInstance;
}

export class FirestoreRepository {
	env: Env;
	FIRESTORE_ACCESS_TOKEN: string;
	tokenExpiry: number;
	projectId: string;

	constructor(env: Env, FIRESTORE_ACCESS_TOKEN: string) {
		this.env = env;
		this.FIRESTORE_ACCESS_TOKEN = FIRESTORE_ACCESS_TOKEN;
		this.tokenExpiry = Date.now() + 55 * 60 * 1000;
		this.projectId = env.FIREBASE_PROJECT_ID;
	}

	static async create(env: Env) {
		const FIRESTORE_ACCESS_TOKEN = await getGoogleAccessToken(
			env,
			'https://www.googleapis.com/auth/datastore',
		);
		return new FirestoreRepository(env, FIRESTORE_ACCESS_TOKEN);
	}

	async ensureFreshToken() {
		if (Date.now() >= this.tokenExpiry) {
			this.FIRESTORE_ACCESS_TOKEN = await getGoogleAccessToken(
				this.env,
				'https://www.googleapis.com/auth/datastore',
			);
			this.tokenExpiry = Date.now() + 55 * 60 * 1000;
		}
	}
	get rootUrl() {
		return `https://firestore.googleapis.com/v1/projects/${this.projectId}/databases/(default)/documents`;
	}

	async getAllUsersFromSchoolID(SCHOOL_ID: string | null) {
		const t0 = Date.now();
		const teacherResults = await this.#runQuery(
			SCHOOL_ID,
			firestoreFields.ROLES.TEACHER,
		);
		const t1 = Date.now();
		const studentResults = await this.#runQuery(
			SCHOOL_ID,
			firestoreFields.ROLES.STUDENT,
		);
		const t2 = Date.now();
		console.log(
			`teacher: ${t1 - t0}ms (${teacherResults.length} docs) | student: ${t2 - t1}ms (${studentResults.length} docs)`,
		);
		return [...teacherResults, ...studentResults];
	}

	async #runQuery(SCHOOL_ID: string | null, collectionId: string) {
		const url = `${this.rootUrl}/${firestoreFields.COLLECTION.SCHOOLS}/${SCHOOL_ID}:runQuery`;
		const query = { structuredQuery: { from: [{ collectionId }] } };

		const response = await fetch(url, {
			method: 'POST',
			headers: {
				'Content-Type': 'application/json',
				Authorization: `Bearer ${this.FIRESTORE_ACCESS_TOKEN}`,
			},
			body: JSON.stringify(query),
		});

		if (!response.ok) {
			console.error(
				'FIRESTORE QUERY ERROR: ',
				response.status,
				await response.json(),
			);
			return [];
		}

		const results = (await response.json()) as FirestoreQueryResult[];
		return results?.filter((r) => r.document).map((r) => r.document);
	}

	async getSchoolDocument(SCHOOL_ID: string) {
		const response = await fetch(
			`${this.rootUrl}/${firestoreFields.COLLECTION.SCHOOLS}/${SCHOOL_ID}`,
			{
				method: 'GET',
				headers: {
					Authorization: `Bearer ${this.FIRESTORE_ACCESS_TOKEN}`,
				},
			},
		);

		if (!response.ok) {
			console.error(
				'FIRESTORE ERROR: ',
				response.status,
				await response.json(),
			);
			return null;
		}
		const result = await response.json();
		return result;
	}

	async getSchoolIdForUser(UID: string) {
		const t0 = Date.now();
		const url = `${this.rootUrl}/${firestoreFields.COLLECTION.SCHOOL_MAP}/${UID}`;

		const response = await fetch(url, {
			headers: { Authorization: `Bearer ${this.FIRESTORE_ACCESS_TOKEN}` },
		});

		if (!response.ok) {
			console.error(
				' FIRESTORE ERROR: Failed to fetch school ID',
				response.status,
			);
			return null;
		}

		const doc = (await response.json()) as FirestoreDocument;
		const t1 = Date.now();
		console.log(`[FUNC] getSchoolId: ${t1 - t0}ms`);
		return doc?.fields?.schoolID?.stringValue ?? null;
	}

	async getAllFcmTokens(SCHOOL_ID: string | null) {
		const t1 = Date.now();
		const document = await this.getAllUsersFromSchoolID(SCHOOL_ID);
		if (document == null || document.length === 0) {
			console.error('Document failed to fetch');
			return null;
		}
		const t2 = Date.now();
		const result = document
			.filter((r) => r?.fields?.fcmToken?.stringValue)
			.map((r) => r?.fields.fcmToken.stringValue);

		console.log(
			`[FUNC] getFcmTokensFromUid -- [FUNC] getAllUsers: ${t2 - t1}ms`,
		);
		// console.log(result)
		return result;
	}

	async getSchoolMapping(UID: string) {
		const url = `${this.rootUrl}/${firestoreFields.COLLECTION.SCHOOL_MAP}/${UID}`;

		const response = await fetch(url, {
			headers: { Authorization: `Bearer ${this.FIRESTORE_ACCESS_TOKEN}` },
		});
		if (!response.ok) return null;
		const doc = (await response.json()) as FirestoreDocument;
		return {
			schoolId: doc?.fields?.schoolId?.stringValue ?? null,
			role: doc?.fields?.role?.stringValue?.toLowerCase() ?? null,
			createdAt: doc?.fields?.createdAt?.stringValue ?? null,
		};
	}
}

interface FirestoreQueryResult {
	document?: {
		fields: Record<string, FirestoreValue>;
		name: string;
	};
}

interface FirestoreValue {
	stringValue?: string;
	integerValue?: string;
	booleanValue?: boolean;
	// add more as you actually use them: mapValue, arrayValue, etc.
}

interface FirestoreDocument {
	name: string;
	fields: Record<string, FirestoreValue>;
	createTime?: string;
	updateTime?: string;
}

export const firestoreFields = Object.freeze({
	FCM_TOKEN: 'fcmToken',
	PHONE_NUMBER: 'phoneNumber',
	NAME: 'name',
	LAST_STATUS: 'lastStatus',
	LAST_STATUS_LOCATION: 'lastStatusLocation',
	LAST_STATUS_AT: 'lastStatusAt',
	UID: 'uid',
	CAN_TRIGGER: 'canTrigger',
	CREATED_AT: 'createdAt',
	SCHOOL_ID: 'schoolId',
	COLLECTION: Object.freeze({
		SCHOOL_MAP: 'users',
		SCHOOLS: 'schools',
	}),

	ROLES: Object.freeze({
		TEACHER: 'teacher',
		STUDENT: 'student',
	}),
});
