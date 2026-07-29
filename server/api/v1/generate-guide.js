import { generateGuide } from "../../lib/openai-service.mjs";

/**
 * [로드맵 생성 API]
 * POST 요청의 프롬프트를 서비스 계층에 전달하고 주차별 로드맵을 응답한다.
 */
export default async function handler(request, response) {
  if (request.method !== "POST") {
    response.setHeader("Allow", "POST");
    return response.status(405).json({ message: "Method not allowed" });
  }

  response.setHeader("Cache-Control", "no-store");
  try {
    const body = typeof request.body === "string"
      ? JSON.parse(request.body)
      : request.body ?? {};
    return response.status(200).json(await generateGuide(body.input));
  } catch (error) {
    return response.status(error?.statusCode ?? 500).json({
      message: error?.message ?? "요청을 처리하지 못했습니다.",
    });
  }
}
