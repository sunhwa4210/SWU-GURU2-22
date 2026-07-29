import assert from "node:assert/strict";
import test from "node:test";

process.env.HOBBYMATE_PROXY_TOKEN = "test-proxy-token";
const { default: handleRequest } = await import("./app.mjs?test");

function responseRecorder() {
  return {
    status: null,
    headers: null,
    body: "",
    writeHead(status, headers) {
      this.status = status;
      this.headers = headers;
    },
    end(body) {
      this.body = body;
    },
  };
}

test("health reports authentication configuration", async () => {
  const response = responseRecorder();

  await handleRequest(
    { method: "GET", url: "/health", headers: {} },
    response,
  );

  assert.equal(response.status, 200);
  assert.equal(JSON.parse(response.body).authenticationConfigured, true);
});

test("root renders the service landing page", async () => {
  const response = responseRecorder();

  await handleRequest(
    { method: "GET", url: "/", headers: {} },
    response,
  );

  assert.equal(response.status, 200);
  assert.match(response.headers["Content-Type"], /^text\/html/);
  assert.match(response.body, /HobbyMate API/);
  assert.match(response.body, /서비스 정상 운영 중/);
});

test("protected routes reject requests without the proxy token", async () => {
  const response = responseRecorder();

  await handleRequest(
    {
      method: "POST",
      url: "/v1/generate-guide",
      headers: {},
    },
    response,
  );

  assert.equal(response.status, 401);
  assert.deepEqual(JSON.parse(response.body), { message: "Unauthorized" });
});
