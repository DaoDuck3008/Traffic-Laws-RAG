import type { Penalty } from "./api/law";

const money = new Intl.NumberFormat("vi-VN");

/** Số liệu lấy từ dữ liệu luật, không lấy từ lời văn của model. */
export function describePenalty(penalty: Penalty) {
  const { fineMin, fineMax, pointsDeducted, suspendMinMonths } = penalty;
  return {
    fine:
      fineMin != null && fineMax != null
        ? `${money.format(fineMin)} – ${money.format(fineMax)} đồng`
        : undefined,
    extras: [
      pointsDeducted != null && `Trừ ${pointsDeducted} điểm bằng lái`,
      suspendMinMonths != null &&
        `Tước bằng lái ${suspendMinMonths}–${penalty.suspendMaxMonths} tháng`,
      penalty.extraPenalty && capitalize(penalty.extraPenalty),
    ].filter((text): text is string => Boolean(text)),
  };
}

function capitalize(text: string) {
  return text.charAt(0).toUpperCase() + text.slice(1);
}
