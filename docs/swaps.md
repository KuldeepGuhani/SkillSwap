# Test swap requests in Postman

Restart SkillSwapApplication in IntelliJ to load the new routes. Sign in again
as [Kuldeep and Rahul](authentication.md). Use the appropriate access token
under Authorization → Bearer Token and leave request bodies empty.

1. As Kuldeep, GET `http://localhost:8080/api/users/me/matches`. Copy Rahul's
   **member ID** from his profile. If he's missing, restore the [matching skills](skills.md).
2. As Kuldeep, POST `http://localhost:8080/api/swap-requests/to/{recipientId}`.
   Replace the placeholder and braces with Rahul's member ID. Expect 201 and
   PENDING. Copy the returned **request ID** from the id field.
3. As Rahul, GET `http://localhost:8080/api/swap-requests/received`. Find the
   same request ID. As Kuldeep, GET `http://localhost:8080/api/swap-requests/sent`.
4. As Rahul, PUT `http://localhost:8080/api/swap-requests/{id}/accept`
   using the request ID. Expect 200 and ACCEPTED. Repeat step 3 to verify.
5. To test another outcome, send a new invitation. Rahul can use PUT with
   `/reject` in place of `/accept`, or Kuldeep can use PUT with `/cancel`.

The invitation covers the two members generally. It doesn't reserve particular
skills. Each pair can have one pending request in either direction. Changes
to skill selections can prevent acceptance. Rejection and cancellation still work.

| Status | Meaning |
| --- | --- |
| 400 | You tried to invite yourself |
| 401 | Sign in again and check your token |
| 403 | The signed-in member cannot perform this action |
| 404 | The member or request doesn't exist |
| 409 | No mutual match, duplicate pending request, or request already decided |

## Track a swap session

Restart the app after installing the session endpoints and log in again.
Use the Bearer token of either participant and leave the body empty.
Find an ACCEPTED request in the sent or received list. The example below
uses request ID 9. Substitute your accepted request ID in both URLs.

1. POST `http://localhost:8080/api/swap-sessions/9/start` returns 201 with
   IN_PROGRESS and the start time.
2. GET `http://localhost:8080/api/swap-sessions/active` shows the session to
   both participants.
3. PUT `http://localhost:8080/api/swap-sessions/9/complete` returns 200 with
   COMPLETED and the completion time. Either person can finish the session.
4. GET `http://localhost:8080/api/swap-sessions/history` shows completed
   sessions, newest completion first. Check that 9 left the active list.

The original request stays ACCEPTED. Each request allows one session.
Starting again, completing twice, or completing before starting returns 409.
An unrelated member trying to start or complete the session gets 403.

