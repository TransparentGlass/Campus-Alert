import { SignJWT, importPKCS8 } from 'jose';
import { Env } from './Env';
export function getGoogleRepo(
	env: Env,
	googleRepoInstance: GoogleRepository | null,
) {
	if (!googleRepoInstance) {
		googleRepoInstance = new GoogleRepository(env);
	}
	return googleRepoInstance;
}
export async function getGoogleAccessToken(env: Env, scope: string) {
	let unformattedPrivateKey = env.FIREBASE_PRIVATE_KEY;

	if (unformattedPrivateKey.includes('\\n')) {
		unformattedPrivateKey = unformattedPrivateKey.replace(/\\n/g, '\n');
	}

	const privateKey = await importPKCS8(unformattedPrivateKey, 'RS256');
	const now = Math.floor(Date.now() / 1000);

	const jwt = await new SignJWT({ scope })
		.setProtectedHeader({ alg: 'RS256' })
		.setIssuedAt(now)
		.setIssuer(env.FIREBASE_CLIENT_EMAIL)
		.setSubject(env.FIREBASE_CLIENT_EMAIL)
		.setAudience('https://oauth2.googleapis.com/token')
		.setExpirationTime(now + 3600)
		.sign(privateKey);

	const response = await fetch('https://oauth2.googleapis.com/token', {
		method: 'POST',
		headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
		body: new URLSearchParams({
			grant_type: 'urn:ietf:params:oauth:grant-type:jwt-bearer',
			assertion: jwt,
		}),
	});

	
	const data = (await response.json()) as Partial<GoogleAccessToken>;
 	if (!response.ok || typeof data.access_token !== 'string') {
 		throw new Error(`Failed to get Google access token: ${response.status}`);
 	}
 	
	return data.access_token;
}

export class GoogleRepository {
	env: Env;
	cachedFcmToken: string | null;
	tokenExpiry: number;

	constructor(env: Env) {
		this.env = env;
		this.cachedFcmToken = null;
		this.tokenExpiry = 0;
	}
	async getCached_FCMToken() {
		if (this.cachedFcmToken && Date.now() < this.tokenExpiry) {
			return this.cachedFcmToken;
		}
		this.cachedFcmToken = await getGoogleAccessToken(
			this.env,
			'https://www.googleapis.com/auth/firebase.messaging',
		);
		this.tokenExpiry = Date.now() + 55 * 60 * 1000; // 55 min, leaving a 5-min safety buffer before Google's actual 1hr expiry
		return this.cachedFcmToken;
	}
}

interface GoogleAccessToken {
	access_token: string;
	expires_in: number;
	token_type: string;
}
