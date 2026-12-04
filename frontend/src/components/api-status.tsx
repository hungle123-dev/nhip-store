import { connection } from "next/server";
import { fetchMeta } from "@/lib/api/server";

/** Dynamic hole inside the static shell: checked on every request. */
export async function ApiStatus() {
  await connection();
  const meta = await fetchMeta();

  if (!meta) {
    return (
      <p role="status" className="text-sm text-red-700">
        API chưa sẵn sàng. Chạy backend ở cổng 8080 rồi tải lại trang.
      </p>
    );
  }

  return (
    <p role="status" className="text-sm text-emerald-700">
      Đã kết nối {meta.name} ({meta.apiVersion}) · giờ máy chủ{" "}
      <time dateTime={meta.serverTime}>{meta.serverTime}</time>
    </p>
  );
}
