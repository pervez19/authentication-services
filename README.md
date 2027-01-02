# Authentication Services

Signs users in, issues tokens, and manages **accounts, users, roles and permissions**.
Every other service trusts the tokens this service signs.

This document explains three things:

1. [How the system is built](#1-system-architecture)
2. [How security works](#3-security-system)
3. [What happens on login and on every API call](#4-login-flow)

---

## 1. System architecture

```
  +-------------+       +-------------------+       +----------------------------+       +------------+
  |   Client    | ----> |      Gateway      | ----> |   Authentication service   | ----> | PostgreSQL |
  |  web / app  |       |       :8080       |       |           :8081            |       | users,     |
  +-------------+       |                   |       |  login, tokens, users,     |       | roles ...  |
                        |  the ONLY public  |       |  roles, permissions        |       +------------+
                        |  entry point      |       +----------------------------+
                        |                   |
                        |                   | ----> +----------------------------+
                        |                   |       |      Product service       |
                        |                   |       |           :8091            |
                        +-------------------+       +----------------------------+

  Shared by the gateway and the authentication service:
    Redis           :6379   blocked tokens, rate-limit counters, API keys

  Helpers used by every service:
    config-server   :8888   gives each service its settings
    discovery       :8761   (Eureka) tells the gateway where each service is running
```

- Clients **never** talk to a service directly. Everything goes through the gateway.
- The services are not trusted blindly either: each one checks the token again (see section 3).

---

## 2. Project structure

A request travels through these layers, top to bottom. Each layer has one job.

```
                     HTTP request (already passed the gateway)
                                   |
                                   v
  +-------------------------------------------------------------------------------+
  |  security/                                                                    |
  |    JwtAuthenticationFilter   WHO are you?     verify token, load user from DB |
  |    AuthenticatedUser         YOUR account     always taken from this user     |
  +-------------------------------------------------------------------------------+
                                   |
                                   v
  +-------------------------------------------------------------------------------+
  |  controller/   *RestController                                                |
  |    @PreAuthorize             ALLOWED?         has the permission              |
  +-------------------------------------------------------------------------------+
                                   |
                                   v
  +-------------------------------------------------------------------------------+
  |  serviceImpl/                RULES            e.g. only a Super Admin may     |
  |                                               change a Super Admin            |
  +-------------------------------------------------------------------------------+
                                   |
                                   v
  +-------------------------------------------------------------------------------+
  |  repository/                 DATA             every query is filtered by      |
  |                                               accountId                       |
  +-------------------------------------------------------------------------------+
                  |                                          |
                  v                                          v
             PostgreSQL                                    Redis

  Supporting folders:
    entity/     database tables (UserEntity is also the AuthenticatedUser)
    dto/        request and response objects
    mapper/     entity <-> dto  (one mapper per entity)
    exception/  turns errors into JSON responses
    helper/     permission names used by @PreAuthorize
```

### Who owns what data

```
  Account "ACC-1"                              Account "ACC-2"
   |                                            |
   +-- Users        alice, bob                  +-- Users        ...
   +-- Custom roles Editor, Reviewer...         +-- Custom roles ...

  Permissions (read-users, create-user...) are shared: one list for all accounts, no account can change it.
  The Super Admin and Admin roles are shared the same way and have every permission.
  Signing up links the new user to those two roles (user_role); no role or permission is copied.
  A role an account creates is its own, always has the code ROLE_CUSTOM, and can do only what its permissions allow.

  ACC-1 can never see or change anything of ACC-2.
  The person who signs up creates a new account and becomes its Super Admin.
  An account has only one Super Admin: nobody can give that role to another user.
```

---

## 3. Security system

### 3.1 The keys: who can create a token, who can only check it

```
  +------------------------------+                    +------------------------------+
  |   Authentication service     |      token         |   Gateway, Product service   |
  |                              | -----------------> |                              |
  |   PRIVATE key                |                    |   PUBLIC key                 |
  |   can CREATE tokens          |                    |   can only CHECK tokens      |
  +------------------------------+                    +------------------------------+

  Nobody except the authentication service can make a valid token.
```

### 3.2 What a token contains

```
  ACCESS TOKEN  (valid 15 minutes)          REFRESH TOKEN  (valid 2 hours)
  +-----------------------------------+     +-----------------------------------+
  | id          unique id (jti)       |     | id          unique id (jti)       |
  | email       alice@acme.com        |     | email       alice@acme.com        |
  | account_id  ACC-1                 |     | type        refresh               |
  | user_id     42  (never changes)   |     | session_start  time of sign-in    |
  | authorities ROLE_ADMIN,           |     |                                   |
  |             read-users, ...       |     | used ONLY to get a new access     |
  | expires     in 15 minutes         |     | token; rejected everywhere else   |
  +-----------------------------------+     +-----------------------------------+
```

### 3.3 Two walls

Every request must get through **both** walls. Wall 2 does not trust wall 1, so a mistake in one wall does
not open the system.

```
            WALL 1: GATEWAY                                 WALL 2: AUTH SERVICE
  +--------------------------------------+       +------------------------------------------------+
  | 1. Rate limit per IP            429  |       | 5. Verify the token again           401        |
  |    10/min on login, password         |       |    + check the blocked list                    |
  |    100/min on everything else        |       | 6. Load the user from the database  401        |
  | 2. API key (gatewayKey header)  401  | ----> |    deleted / disabled users are out            |
  | 3. Token: signed by us,         401  |       | 7. Permission (@PreAuthorize)       403        |
  |    not expired, not refresh          |       | 8. Account = the user's own, always            |
  | 4. Token not blocked (Redis)    401  |       | 9. Business rules                   403 / 404  |
  +--------------------------------------+       +------------------------------------------------+
```

| Check | What it stops |
|---|---|
| Rate limit | Password guessing, floods |
| API key | Unknown apps calling the API |
| Token check | Fake, expired or stolen-and-logged-out tokens |
| Load user from DB | A user deleted or disabled 1 minute ago still holding a valid token |
| Permission | A user doing what their role does not allow |
| Account id | A user of ACC-1 reading or changing ACC-2 data |
| Business rules | An Admin changing the Super Admin; changing the shared Super Admin or Admin role; deleting the last Super Admin; deactivating the Super Admin; assigning the Super Admin role; changing your own roles, deactivating or deleting yourself; giving permissions (directly or through a role) that you do not have |

---

## 4. Login flow

```
 CLIENT                    GATEWAY                AUTH SERVICE               REDIS / DB

    |                         |                         |                         |

    | POST /auth/signin       |                         |                         |

    |------------------------>|                         |                         |

    | {email, password}       |                         |                         |

    | + gatewayKey            |                         |                         |

    |                         |                         |                         |

    |                         | count request (IP)      |                         |

    |                         |-------------------------------------------------->|

    |                         | 1. rate limit 10/min    |                         |

    |                         | 2. API key valid?       |                         |

    |                         | 3. public path:         |                         |

    |                         |    no token needed      |                         |

    |                         |                         |                         |

    |                         | forward                 |                         |

    |                         |------------------------>|                         |

    |                         |                         | find user by email      |

    |                         |                         |------------------------>|

    |                         |                         | user + roles            |

    |                         |                         |<------------------------|

    |                         |                         | 4. BCrypt: password ok? |

    |                         |                         |    wrong -> 401         |

    |                         |                         | 5. sign 2 tokens with   |

    |                         |                         |    the PRIVATE key      |

    |                         |                         |                         |

    |                         | 200 + tokens            |                         |

    |                         |<------------------------|                         |

    | access (body) + refresh |                         |                         |

    |<------------------------|                         |                         |

    | (HttpOnly cookie)       |                         |                         |

    |                         |                         |                         |
```

- Steps 1-3 run in the gateway, steps 4-5 in the authentication service.
- The password is never stored, only its BCrypt hash.

---

## 5. API call flow (any request after login)

Example: an Admin of account `ACC-1` renames a role. Every protected API call goes through the same steps.

```
 CLIENT                    GATEWAY                AUTH SERVICE               REDIS / DB

    |                         |                         |                         |

    | PUT /api/v1/roles       |                         |                         |

    |------------------------>|                         |                         |

    | Bearer access token     |                         |                         |

    | + gatewayKey + body     |                         |                         |

    |                         |                         |                         |

    |                         | rate count, API key     |                         |

    |                         |-------------------------------------------------->|

    |                         | ok                      |                         |

    |                         |<--------------------------------------------------|

    |                         | 1. rate limit 100/min   |                         |

    |                         | 2. API key valid?       |                         |

    |                         | 3. token signature +    |                         |

    |                         |    expiry (PUBLIC key)  |                         |

    |                         |                         |                         |

    |                         | token blocked?          |                         |

    |                         |-------------------------------------------------->|

    |                         | no                      |                         |

    |                         |<--------------------------------------------------|

    |                         | 4. find a running       |                         |

    |                         |    instance (Eureka)    |                         |

    |                         |                         |                         |

    |                         | forward                 |                         |

    |                         |------------------------>|                         |

    |                         |                         | 5. verify token again   |

    |                         |                         | token blocked?          |

    |                         |                         |------------------------>|

    |                         |                         | no                      |

    |                         |                         |<------------------------|

    |                         |                         | load user by email      |

    |                         |                         |------------------------>|

    |                         |                         | user, roles, account    |

    |                         |                         |<------------------------|

    |                         |                         | 6. user active?         |

    |                         |                         | 7. has permission?      |

    |                         |                         | 8. use my account id    |

    |                         |                         | 9. business rules       |

    |                         |                         |                         |

    |                         |                         | save                    |

    |                         |                         |------------------------>|

    |                         | 200 + data              |                         |

    |                         |<------------------------|                         |

    | 200 + data              |                         |                         |

    |<------------------------|                         |                         |

    |                         |                         |                         |
```

If any step fails, the request stops right there:

| Step | Fails when | Answer |
|---|---|---|
| 1 | too many requests from this IP | `429` |
| 2 | missing or unknown API key | `401` |
| 3 | no token, fake token, expired token, refresh token | `401` |
| 4 / 5 | token was blocked (logout, password change, user deleted) | `401` |
| 6 | user deleted or disabled since login | `401` |
| 7 | user lacks the permission | `403` |
| 9 | data belongs to another account / rule broken | `404` / `403` |

---

## 6. Token life: refresh, logout, blocking

A token cannot be deleted once issued, so blocked tokens are kept in a **blocked list in Redis** until they
would have expired anyway. Both walls read that list.

```
  LOGIN  ----------------------->  access token (15 min, in the body) + refresh token (2 h, HttpOnly cookie)

     ... 15 minutes later the access token expires ...

  REFRESH  (cookie, no body) --->  NEW access token + NEW refresh token
                                    the old refresh token is marked "used"

           someone sends a "used" refresh token again?
             -> it was stolen  -> ALL sessions of that user are blocked

  12 HOURS AFTER SIGN-IN  ------>  refreshing stops: the user must sign in again (maxSessionInMs)

  LOGOUT  ---------------------->  both tokens go on the blocked list and the cookie is deleted
                                   (works with an expired access token too)

  PASSWORD CHANGED / USER DELETED -> every token of that user is blocked
```

The refresh token is never in a response body: page scripts can't read it. `applications.refreshCookie.sameSite`
is `Strict` by default; use `None` only when the frontend and the API are on different sites (e.g. a tunnel).

### Password

```
  NOT SIGNED IN: "forgot password"
    1. user gives email  -> same answer whether the email exists or not
    2. email with a one-time link (valid 15 min, works once)
       link = applications.rootUrl + /reset-password?token=...
    3. user sets new password with the token -> all sessions blocked

  SIGNED IN: "reset password"
    1. needs a valid access token  AND  the current password
    2. new password saved -> all sessions blocked -> sign in again
```

`applications.rootUrl` (config-server, `authentication-services.yml`) is the frontend address. Change it for
each environment (local, UAT, production).

---

## 7. Lists: search, paging, sorting

`GET /api/v1/users`, `/roles` and `/permissions` take the same parameters as the partner service lists:

| Parameter | Default | Meaning |
|---|---|---|
| `search` | - | text contained in name / email (users), name / description (roles), name / value / description (permissions) |
| `roleId` | - | users only: users who have this role |
| `enabled` | - | users only: `true` = active, `false` = deactivated |
| `isDefault` | - | roles only: `true` = the shared Super Admin and Admin, `false` = the account's own |
| `createdAtFrom`, `createdAtTo` | - | users and roles only: created in this period, epoch milliseconds, both included |
| `isPagedResult` | `true` | `false` returns the whole list as a plain array |
| `pageNo`, `pageSize` | `0`, `10` | first page is 0; at most 100 per page |
| `sortBy`, `sortDirection` | `createdAt`, `DESC` | other fields: `name`, `updatedAt`, plus `email` (users), `code` (roles), `value` (permissions) |

A page is `{ content, currentPage, pageSize, totalPage, totalRecord }`.

---

## 8. Run locally

Start in this order: PostgreSQL (`db-acl`, apply [db/](db/) scripts) -> Redis -> `config-server` ->
`discovery` -> `authentication-services` -> `gateway-services`. Build and test with JDK 17: `./mvnw test`.
Build [platform-client](../platform-client/README.md) first (`mvn install`): it checks the service tokens of `/internal/v1/users/{id}`,
which notification-service uses to check that a recipient belongs to the account.
