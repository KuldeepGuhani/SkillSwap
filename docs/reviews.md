# Review a completed swap in Postman

Restart SkillSwapApplication and [sign in](authentication.md) again. Use
Authorization → Bearer Token for all requests. Reviews are visible to signed-in members.

1. GET `http://localhost:8080/api/swap-sessions/history`. Choose a completed
   session and copy its requestId. These examples use 9.
2. As one participant, POST `http://localhost:8080/api/swap-sessions/9/reviews`.
   Choose Body → raw → JSON.

   ```json
   {
     "rating": 5,
     "feedback": "The React examples helped me understand state."
   }
   ```

   Use a rating from 1 to 5 and optional feedback up to 1,000 characters.
   Expect 201. The server sets reviewerId from your token and recipientId
   from the other participant. Copy recipientId for the next two requests.
3. GET `http://localhost:8080/api/users/71/reviews`, replacing 71 with
   recipientId. The most recent review appears first.
4. GET `http://localhost:8080/api/users/71` with the same ID. Check
   averageRating and reviewCount. Members with no reviews have a null
   average and a count of zero.
5. Repeat step 2 with the other participant's token to review the first
   participant. Each person gets one review per session.

Invalid ratings return 400. A nonparticipant gets 403. An unknown session
returns 404. An active session or repeated submission returns 409.

