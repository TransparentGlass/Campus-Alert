import { firestoreFields } from './FirestoreRepository';
import { TriggerRequestBody } from './sendFcmMessage';

export function isTriggerRequestBody(
	body: unknown,
): body is TriggerRequestBody {
	return (
		typeof body == 'object' &&
		body != null &&
		'type' in body &&
		(body.type === 'LOCKDOWN' || body.type === 'ALL_CLEAR')
	);
}

export function isFromSchool(
	requestSchoolId: string | undefined,
	dbSchoolId: string | null,
): boolean {
	if (requestSchoolId !== dbSchoolId) {
		console.error(`School Id inconsistent ${requestSchoolId} != ${dbSchoolId}`);
		return false;
	}
	return true;
}

export function canTrigger(role: string | null): boolean {
	if (role !== firestoreFields.ROLES.TEACHER) {
		console.error(
			`${role} !== ${firestoreFields.ROLES.TEACHER} Role cannot trigger lockdown`,
		);
		return false;
	}

	return true;
}
