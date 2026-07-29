import handleRequest from "../app.mjs";

export default function health(request, response) {
  request.url = "/health";
  return handleRequest(request, response);
}
