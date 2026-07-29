import handleRequest from "../app.mjs";

export default function index(request, response) {
  request.url = "/";
  return handleRequest(request, response);
}
