import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { Plus, Pencil } from "lucide-react";
import { getAdminRooms } from "@/api/admin";
import FacilityEditorDrawer from "@/components/admin/FacilityEditorDrawer";
import { LoadingRows, QueryError } from "@/components/admin/QueryFeedback";
import type { RoomType } from "@/types/room";
export default function AdminRoomsPage() {
  const rooms = useQuery({ queryKey: ["adminRooms"], queryFn: getAdminRooms });
  const [type, setType] = useState<RoomType>("ROOM");
  const [editor, setEditor] = useState<{
    id: number | null;
    type: RoomType;
  } | null>(null);
  const data = rooms.data ?? [];
  const units = data
    .filter((room) => room.type === type)
    .sort((a, b) => a.name.localeCompare(b.name, "ko", { numeric: true }));
  const summary = [
    ["전체 시설", data.length],
    ["접수 중", data.filter((room) => room.saleEnabled).length],
    ["예약 중지", data.filter((room) => !room.saleEnabled).length],
  ];
  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h2 className="text-2xl font-bold">객실 관리</h2>
          <p className="mt-1 text-lg text-slate-700">
            객실과 평상의 기본 정보와 예약 접수 여부를 관리합니다.
          </p>
        </div>
        <button
          type="button"
          onClick={() => setEditor({ id: null, type })}
          className="inline-flex w-full justify-center sm:w-auto min-h-14 items-center gap-2 rounded-lg bg-slate-900 px-3 text-lg font-semibold text-white"
        >
          <Plus size={17} />새 시설 등록
        </button>
      </div>
      {rooms.isLoading ? (
        <LoadingRows />
      ) : rooms.isError ? (
        <QueryError onRetry={() => void rooms.refetch()} />
      ) : (
        <>
          <div className="grid grid-cols-3 gap-2 text-center">
            {summary.map(([label, count]) => (
              <div
                key={label}
                className="rounded-lg border border-slate-200 bg-white px-1 py-3"
              >
                <p className="text-base text-slate-700">{label}</p>
                <p className="mt-1 text-xl font-bold">{count}</p>
              </div>
            ))}
          </div>
          <div className="grid grid-cols-2 gap-3">
            {(["ROOM", "PYEONGSANG"] as const).map((value) => (
              <button
                key={value}
                type="button"
                aria-pressed={type === value}
                onClick={() => setType(value)}
                className={`min-h-14 rounded-lg border px-4 text-lg font-semibold ${type === value ? "border-slate-500 bg-slate-100 text-slate-900 font-semibold" : "border-slate-300 bg-white text-slate-600"}`}
              >
                {value === "ROOM" ? "객실" : "평상"} (
                {data.filter((room) => room.type === value).length})
              </button>
            ))}
          </div>
          <section
            aria-label="등록된 시설"
            className="grid grid-cols-1 gap-3 sm:grid-cols-2 xl:grid-cols-3"
          >
            {units.map((room) => (
              <button
                key={room.roomId}
                type="button"
                aria-label={`${room.name} 수정`}
                onClick={() => setEditor({ id: room.roomId, type: room.type })}
                className="min-w-0 rounded-lg border border-slate-200 bg-white p-4 break-words text-left hover:border-slate-500"
              >
                <h3 className="font-semibold">{room.name}</h3>
                <p className="mt-3 font-bold">
                  {room.price.toLocaleString()}원
                  <span className="ml-1 text-base font-normal text-slate-700">
                    / {room.type === "ROOM" ? "박" : "일"}
                  </span>
                </p>
                <p className="mt-1 text-base text-slate-700">
                  최대 {room.maxGuests}명
                </p>
                <p className="mt-1 text-base text-slate-700">
                  전체 수량 {room.stockCount}개
                </p>
                <p
                  className={`mt-3 text-base font-medium ${room.saleEnabled ? "text-green-800" : "text-slate-700"}`}
                >
                  {room.saleEnabled ? "● 예약 접수 중" : "○ 예약 중지"}
                </p>
                <span className="mt-4 flex items-center gap-1.5 border-t border-slate-100 pt-3 text-base font-medium">
                  <Pencil size={20} />
                  수정
                </span>
              </button>
            ))}
          </section>
          {!units.length && (
            <p className="rounded-lg border border-slate-200 bg-white p-8 text-center text-lg text-slate-700">
              등록된 {type === "ROOM" ? "방" : "평상"}이 없습니다. 새 시설을
              등록해 주세요.
            </p>
          )}
        </>
      )}
      {editor && (
        <FacilityEditorDrawer
          key={editor.id ?? "new"}
          roomId={editor.id}
          type={editor.type}
          onClose={() => setEditor(null)}
        />
      )}
    </div>
  );
}
