# Try skills in Postman

Start SkillSwap and [log in](authentication.md). Select **Authorization → Bearer Token**
on each request and paste your access token. Leave the request body empty.

1. Send **GET** `http://localhost:8080/api/skills`. Find Java and React in the
   response. Use their actual IDs in the following URLs. The examples assume
   Java has ID 1 and React has ID 2.
2. Send **PUT** `http://localhost:8080/api/users/me/skills/1/TEACH`.
3. Send **PUT** `http://localhost:8080/api/users/me/skills/2/LEARN`.
   Both return 204 with an empty body. Repeating a request keeps one selection.
4. Send **GET** `http://localhost:8080/api/users/me/skills`. You should see
   these entries if you started with no selections.

   ```json
   [
     {"skillId": 1, "name": "Java", "direction": "TEACH"},
     {"skillId": 2, "name": "React", "direction": "LEARN"}
   ]
   ```

5. To view a member's skills, send **GET** `http://localhost:8080/api/users/5/skills`
   with their account ID in place of 5. All signed-in members can see selections.
6. Send **DELETE** `http://localhost:8080/api/users/me/skills/1/TEACH`.
   Repeat step 4. Only your Java teaching selection should be gone.

Use uppercase TEACH or LEARN. You can choose both for one skill. A missing
or expired token returns 401, an invalid direction returns 400, and selecting
an unknown skill returns 404. DELETE returns 204 even if already absent.

## Find a swap partner in Postman

Use two fresh accounts and the actual skill IDs from step 1. All paths below
start at `http://localhost:8080`.

1. With Kuldeep's token, repeat steps 2 and 3 to teach Java and learn React.
2. With Rahul's token, send **PUT** `/api/users/me/skills/2/TEACH`.
   **GET** `/api/users/me/matches` should omit Kuldeep because Rahul hasn't
   chosen anything to learn yet.
3. Still as Rahul, send **PUT** `/api/users/me/skills/1/LEARN`. Repeat the
   GET request. Kuldeep's public profile should appear once.
4. Switch back to Kuldeep's token and repeat the GET request. Look for Rahul.
   To see his skills, use his returned id in step 5 above.
