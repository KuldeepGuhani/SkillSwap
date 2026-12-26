# Testing profiles in Postman

1. [Log in](authentication.md) and copy the access token. In Postman select
   **Authorization → Bearer Token** for each request below.
2. Send **GET** `http://localhost:8080/api/users/me`. Save your account ID.
3. Send **PUT** to the same URL. Choose **Body → raw → JSON**.

   ```json
   {
     "displayName": "Kuldeep",
     "bio": "I teach Java and want to learn React.",
     "location": "Delhi",
     "profileImageUrl": null
   }
   ```

   PUT replaces all four editable fields. Always include your display name.
   Omitted optional fields are cleared. For a picture, supply an HTTPS URL.
   The server uses the account ID in the verified token. The request cannot
   change the account email or password.

4. Repeat the GET request to see the saved values. Send **GET**
   `http://localhost:8080/api/users/1` using your saved ID in place of 1.
   This shows the details other signed-in members can see. It excludes
   your email, password hash and timestamps.

A missing or expired access token returns 401. A blank display name or invalid
picture URL returns 400. An unknown account ID returns 404.
