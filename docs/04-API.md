# API

| Method and path | Access | Success | Errors |
| --- | --- | --- | --- |
| POST /api/auth/register | Public | 201 | 400, 409 |
| POST /api/auth/login | Public | 200 | 401 |
| GET /api/events | Logged in | 200 | 401 |
| GET /api/events/search | Logged in | 200 | 400, 401 |
| POST /api/events | Admin | 201 | 400, 403, 409 |
| PUT /api/events/{id} | Admin | 200 | 400, 403, 404, 409 |
| DELETE /api/events/{id} | Admin | 204 | 403, 404, 409 |
| POST /api/events/{id}/book | Logged in | 201 | 400, 404, 409 |
| POST /api/events/{id}/add-seats | Admin | 200 | 400, 403, 404 |
| GET /api/bookings/me | Logged in | 200 | 401 |
| POST /api/bookings/{id}/cancel | Owner | 200 | 403, 404, 409 |

Search parameters: `name`, `venue`, `category`, `from`, `to`, `minPrice`, `maxPrice`.

Bodies: book `{"tickets": 2}`, add seats `{"seats": 50}`.

Error format: `{"status": 409, "message": "...", "requestId": "..."}`
