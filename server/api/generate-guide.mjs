import handleRequest from "../app.mjs";

export default function generateGuide(request, response) {
  request.url = "/v1/generate-guide";
  return handleRequest(request, response);
}
