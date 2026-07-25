import { Env } from './Env';

export async function sendFcmMessage(
	env: Env,
	FCM_ACCESS_TOKEN: string,
	FCM_RECIPIENT_TOKEN: string,
	UID: string,
	body: TriggerRequestBody,
) {
	const timestamp = Math.floor(Date.now() / 1000).toString();

	const payload = {
		message: {
			token: FCM_RECIPIENT_TOKEN,
			data: {
				type: body.type,
				timestamp,
				triggeredBy: `${UID}`,
			},
			android: { priority: 'high' },
		},
	};

	const url = `https://fcm.googleapis.com/v1/projects/${env.FIREBASE_PROJECT_ID}/messages:send`;
	const response = await fetch(url, {
		method: 'POST',
		headers: {
			Authorization: `Bearer ${FCM_ACCESS_TOKEN}`,
			'Content-Type': 'application/json',
		},
		body: JSON.stringify(payload),
	});

	const responseData = await response.json();

	if (!response.ok) {
		console.error('FCM send failed', payload.message.token, responseData);
	}

	return response.ok;
}

export interface TriggerRequestBody {
	schoolId?: string;
	type: 'LOCKDOWN' | 'ALL_CLEAR';
}
