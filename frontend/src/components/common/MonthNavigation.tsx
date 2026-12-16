import { ChevronLeft, ChevronRight } from "lucide-react";
export default function MonthNavigation({
  month,
  onChange,
  previousDisabled = false,
  nextDisabled = false,
}: {
  month: Date;
  onChange: (month: Date) => void;
  previousDisabled?: boolean;
  nextDisabled?: boolean;
}) {
  return (
    <div className="flex items-center justify-between gap-3">
      <button
        type="button"
        aria-label="이전 달"
        disabled={previousDisabled}
        onClick={() =>
          onChange(new Date(month.getFullYear(), month.getMonth() - 1, 1))
        }
        className="flex h-11 w-11 items-center justify-center rounded-full border disabled:opacity-30"
      >
        <ChevronLeft size={20} />
      </button>
      <h3 className="font-bold">
        {month.getFullYear()}년 {month.getMonth() + 1}월
      </h3>
      <button
        type="button"
        aria-label="다음 달"
        disabled={nextDisabled}
        onClick={() =>
          onChange(new Date(month.getFullYear(), month.getMonth() + 1, 1))
        }
        className="flex h-11 w-11 items-center justify-center rounded-full border disabled:opacity-30"
      >
        <ChevronRight size={20} />
      </button>
    </div>
  );
}
