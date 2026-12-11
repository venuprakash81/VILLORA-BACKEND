# VILORA Backend - Payment Endpoint Fix

## What was corrected
- Added `POST /api/payments/create-order` as a real Razorpay order-creation endpoint.
- The request DTO now matches the frontend's expected fields: `amount`, `currency`, `customerId`, `customerName`, `email`, and `phone`.
- Only `amount` is mandatory to create the Razorpay order. Optional customer metadata no longer causes the six-field validation failure.
- Amount is converted from rupees to paise before sending it to Razorpay.
- Kept the existing UPI/manual payment endpoints in `PaymentController` (`POST /api/payments`, admin verification, owner delivery, customer receipt, and payout).
- Updated global CORS to allow `localhost:3000` and `localhost:5173`.

## Configure Razorpay before running
Set environment variables in the terminal used to start Spring Boot:

### Windows PowerShell
```powershell
$env:RAZORPAY_KEY_ID="rzp_test_your_key_id"
$env:RAZORPAY_KEY_SECRET="your_test_key_secret"
.\mvnw.cmd spring-boot:run
```

Or put values in `application.properties` locally (do not commit live secrets):
```properties
razorpay.key-id=rzp_test_your_key_id
razorpay.key-secret=your_test_key_secret
```

The endpoint intentionally returns HTTP 503 if credentials are missing. It does not fabricate a successful order.

## Frontend request
```javascript
const response = await axios.post(
  "http://localhost:8081/api/payments/create-order",
  {
    amount: 499.00,
    currency: "INR",
    customerId: 12,
    customerName: "Customer Name",
    email: "customer@example.com",
    phone: "9876543210"
  }
);
```

The response contains Razorpay `id`, `amount`, `currency`, `status`, and `key`.
Use the returned `id` with Razorpay Checkout on the frontend.

## Important
- This endpoint creates a Razorpay order; it does not itself capture or verify payment.
- Verify the Razorpay payment signature on the backend after checkout before marking an order as paid.
- Do not store UPI PINs or OTPs.
- Keep live Razorpay secrets out of source control.
- The existing manual UPI endpoint `POST /api/payments` is separate and still requires its original payment details.
