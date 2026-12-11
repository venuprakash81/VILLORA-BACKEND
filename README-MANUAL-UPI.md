

## Payment flow
1. Admin configures the admin UPI ID and QR image using `/api/admin/payment-settings`.
2. Customer pays manually using a UPI app (Google Pay, PhonePe, Paytm, etc.).
3. Customer submits the UPI transaction/reference ID to `/api/payments/create-order`.
4. Payment is saved as `WAITING_ADMIN_VERIFICATION`.
5. Admin checks the actual bank/UPI credit before verifying the payment.
6. Owner marks delivery, customer confirms receipt, and admin records the owner's payout reference.

A submitted UPI reference is not automatic proof of payment. Verify actual credit in the bank/UPI account before confirming.

## Create payment request

POST `http://localhost:8081/api/payments/create-order`

Content-Type: `application/json`

```json
{
  "orderCode": "VILORA-ORDER-101",
  "customerName": "Customer Name",
  "customerEmail": "customer@example.com",
  "ownerName": "Shop Owner",
  "ownerUpiId": "owner@upi",
  "orderAmount": 500.00,
  "customerTransactionId": "UPI-REFERENCE-123456"
}
```

All seven fields are required. `orderAmount` must be at least 1.00. `customerEmail` must be a valid email address.

The existing `POST /api/payments` endpoint is also retained.

## Admin key
`application.properties` contains `app.admin-api-key=vilora-admin-2026-secret` as a local development value. Change it before deployment and keep it private. Admin endpoints require the `X-Admin-Key` request header.

## Run
From this folder (the folder containing `pom.xml`):

```bash
mvn clean spring-boot:run
```

Ensure MySQL is running and the database connection in `src/main/resources/application.properties` matches your local setup.
