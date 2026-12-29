# SIWC on Android — Compatibility Gate

**Status:** Official documentation reviewed · implementation contract requires resolution

## What the official documentation confirms

OpenAI's native mobile guide says Android apps must launch authorization in Chrome Custom Tabs and can receive the authorization code through a registered HTTPS Android App Link. It also says to use a public OAuth client, exact registered HTTPS redirect URI, fresh state/nonce/PKCE, and a standards-compliant OAuth/OIDC implementation. OpenAI currently provides no dedicated Android SDK or native sample.

The open-source ChatGPT plan-usage registration guide separately documents the dynamic registration flow:
- First registration uses `client_id=dynamic_agent_client`.
- The callback uses an HTTP loopback URI on `127.0.0.1`, with the fixed `/auth/callback` path.
- The callback returns the issued client ID, which must be retained.
- Token exchange uses the issued client ID, PKCE verifier and the exact same loopback redirect URI.
- Inference requires the granted `chatgpt.tokens.use.direct` scope.

## Unresolved contract

The native mobile guide documents HTTPS App Links and public OAuth clients. The open-source plan-usage guide documents dynamic client registration and a loopback callback. The reviewed documentation does not explicitly show how to combine the open-source dynamic-registration/token-sharing contract with the Android HTTPS App Link callback.

These are not interchangeable redirect URIs. Do not change the redirect URI between authorization and token exchange, and do not assume that a static OAuth client automatically receives open-source ChatGPT plan-usage permission.

## Required resolution before implementation

1. Confirm from OpenAI's current SIWC registration guidance or an official mobile sample that the open-source plan-usage flow accepts the Android HTTPS App Link callback.
2. Confirm whether the app must use a registered public OAuth client or `dynamic_agent_client` for the plan-usage flow.
3. Confirm the exact registration, callback and token-exchange parameters for that supported mobile flow.
4. Implement only that documented contract.
5. If no supported combined flow is documented, leave SIWC visibly blocked and request clarification through OpenAI's official developer support. Do not substitute ChatGPT web sessions, cookies, unofficial endpoints or a proxy that impersonates the user.

## References

- https://developers.openai.com/siwc/native-mobile
- https://developers.openai.com/siwc/token-sharing-open-source/sign-in
- https://developers.openai.com/cookbook/articles/sign-in-with-chatgpt
