# Account API

All paths below start at `/api/v1`. See [authentication](AUTH.md), [security](SECURITY.md) and [ADR 0003](../../../../../../../../docs/engineering/adr/0003-account-access.md).

## Permissions and responses

| Request | Caller | Successful response |
| --- | --- | --- |
| POST /auth/register | Anyone | 200 with a verification message. The account starts pending. |
| GET /users/{id} | Signed-in user | 200 public summary of an active, verified account, even when the caller is the owner or an administrator |
| GET /users/me | Owner identified by the session | 200 owner view, also returned by login and refresh |
| PUT /users/{id} | Owner only | 200 owner view |
| PUT /users/{id}/complete-profile | Owner with incomplete profile | 200 owner view, once |
| GET /users?page=0&size=20 | Administrator | 200 page of admin views, newest first, zero-based page, size 1–100 |
| GET /admin/users/{id} | Administrator | 200 admin view |
| PUT /admin/users/{id} | Administrator | 200 admin view after correcting an existing driver's license |
| DELETE /users/{id} | Administrator | 204 after soft deletion |

The list envelope contains `content`, `page`, `size`, `totalElements`, `totalPages` and `last`. Expect 400 for invalid account inputs or invalid transitions, 401 for missing or invalid authentication, 403 for an unauthorized operation with a valid body and 404 for a missing or non-public target on a summary read.

### Field lists

- **Public** includes `id`, `name`, `photo` and `rating`. Only these fields enter `public-users-v1::<id>`. Updates, profile completion and deletion evict the entry after commit. A brief stale read is possible. Old `users::` entries are ignored and expire under their original TTL.
- **Owner** includes the public fields plus `lastname`, `birthDate`, computed `age`, `sex`, `address`, `email`, `phone`, `verified`, `profileComplete`, `status`, `createdAt` and `updatedAt`.
- **Admin** includes `id`, `name`, `lastname`, `email`, `verified`, `profileComplete`, `status` and `licenseNumber` (null for non-drivers). The operator grant history is separate.

Private views bypass Redis. No view returns national ID, salary, role assignments, password data or token material.

## Writes and compatibility

Registration requires name, lastname, birthDate, sex, cin, email, phone and password. Address and photo are optional. Google creates an incomplete passenger profile. Completion accepts cin, phone, birthDate, sex and optional address. Use ISO dates and eight digits for cin.

Owner edits apply non-null values for name, lastname, birthDate, sex, address, phone and photo. Admin corrections accept only a nonblank licenseNumber up to 50 characters. Unknown account fields are rejected. Role selection, pay data and activation flags are outside these contracts.

**Breaking change.** Remove roles, salary and licenseNumber from registration clients. POST /users is denied for everyone. The role-filtered user list was retired. Use the appropriate read route above. Never derive authorization from a profile or decode browser cookies to determine permissions. Deploy server and UI together. The trip publication integration is pending.
