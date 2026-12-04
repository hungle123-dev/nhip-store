import { Suspense } from "react";
import { ApiStatus } from "@/components/api-status";

export default function Home() {
  return (
    <main className="mx-auto flex w-full max-w-3xl flex-1 flex-col justify-center gap-6 px-6 py-24">
      <p className="text-muted-foreground text-sm font-semibold tracking-[0.3em] uppercase">NHỊP</p>
      <h1 className="text-4xl font-bold tracking-tight sm:text-5xl">
        Đồ thể thao cho nhịp sống của bạn.
      </h1>
      <p className="text-muted-foreground max-w-xl text-lg">
        Cửa hàng đang được xây dựng. Trang này kiểm tra đường đi từ storefront qua API tới cơ sở dữ
        liệu.
      </p>
      <Suspense fallback={<p className="text-muted-foreground text-sm">Đang kiểm tra API…</p>}>
        <ApiStatus />
      </Suspense>
    </main>
  );
}
