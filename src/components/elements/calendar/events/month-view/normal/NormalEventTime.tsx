/* eslint-disable import/no-duplicates */

import { format } from "date-fns";
import { et } from "date-fns/locale";

import { cn } from "@/lib";

interface Props {
  start: Date | null;
  /** When the Training ends; left out where it isn't known yet, like the creation preview */
  end?: Date | null;
  isHighlighted: boolean;
  dayView?: boolean;
}

const time = (date: Date) => format(date, "HH:mm", { locale: et });

export const NormalEventTime = ({ start, end, isHighlighted, dayView = false }: Props) => (
  <p
    id="normal-event"
    data-highlighted={isHighlighted || undefined}
    className={cn(
      // The Groups wrap under the time first; a day too narrow for the whole range breaks it
      // after the dash, the only place it can break
      "font-number",
      dayView
        ? "text-lg font-semibold"
        : "sm:text-sm text-left md:text-base font-semibold xs:text-[0.7rem] text-[0.6rem]",
      isHighlighted && "underline text-red-500",
    )}
  >
    {start ? time(start) : "00:00"}
    {start && end && `–${time(end)}`}
  </p>
);
