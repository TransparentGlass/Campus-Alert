/// <reference types="@cloudflare/workers-types" />
export interface Env {
	FIREBASE_PROJECT_ID: string;
	FIREBASE_PRIVATE_KEY: string;
	FIREBASE_CLIENT_EMAIL: string;
	PUBLIC_JWK_CACHE_KV: KVNamespace;
}
