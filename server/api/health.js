/**
 * [서버 상태 확인 API]
 * 서버 실행 여부와 OpenAI 환경 변수 설정 상태를 반환한다.
 */
export default function handler(request, response) {
  if (request.method !== "GET") {
    response.setHeader("Allow", "GET");
    return response.status(405).json({ message: "Method not allowed" });
  }

  response.setHeader("Cache-Control", "no-store");
  return response.status(200).json({
    ok: true,
    openAiConfigured: Boolean(process.env.OPENAI_API_KEY),
  });
}
