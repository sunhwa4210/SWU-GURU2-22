import { createServer } from "node:http";
import handleRequest from "./app.mjs";

const port = Number.parseInt(process.env.PORT ?? "8787", 10);
const host = process.env.HOST ?? "127.0.0.1";

createServer(handleRequest).listen(port, host, () => {
  console.log(`HobbyMate analysis server: http://${host}:${port}`);
});
