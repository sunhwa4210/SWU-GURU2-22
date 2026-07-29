import handleRequest from "../app.mjs";

export default function analyzeVideo(request, response) {
  request.url = "/v1/analyze-video";
  return handleRequest(request, response);
}
