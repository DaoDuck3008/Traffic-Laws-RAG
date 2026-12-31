import { CarFront, Motorbike, Scale } from "lucide-react";
import type { Vehicle } from "@/lib/api/law";

const vehicles = {
  O_TO: { label: "Ô tô", Icon: CarFront },
  XE_MAY: { label: "Xe máy", Icon: Motorbike },
};

export function vehicleInfo(vehicle: Vehicle | null) {
  return vehicle ? vehicles[vehicle] : { label: "Quy định chung", Icon: Scale };
}
