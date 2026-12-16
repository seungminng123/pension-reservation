import { addDays, formatDate } from "@/utils/date";

// 서버 application.properties의 reservation.max-* 값과 같아야 합니다.
export const MAX_ROOM_NIGHTS = 7;
export const MAX_ADVANCE_DAYS = 90;

export const getLastCheckIn = () =>
  addDays(formatDate(new Date()), MAX_ADVANCE_DAYS);

export const getLastCheckOut = (checkIn: string) =>
  addDays(checkIn, MAX_ROOM_NIGHTS);
