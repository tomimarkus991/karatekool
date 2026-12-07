import { isSameDay, parseISO } from "date-fns";
import { motion } from "framer-motion";

import { DeleteEventPopoverContent, MapGroupLetter, NormalEventTime } from "@/components";
import { useCalendarFilters } from "@/context";
import { useDeleteCalendarEvent } from "@/hooks";
import { cn, showsTraining } from "@/lib";
import { EventData, GroupData, SEventTrailer } from "@/types";

import { Popover, PopoverTrigger } from "../../../../Popover";

interface Props {
  event: EventData;
  date: Date;
}
interface NormalEventDisplayProps {
  event: {
    start: string | null;
    normal_event_end?: string | null;
    is_highlighted: boolean;
    name?: string | null;
  };
  groups: GroupData[];
  eventTrailer: SEventTrailer | null;
  description: string | null;
}

export const NormalEventDisplay = ({
  event,
  groups,
  eventTrailer,
  description,
}: NormalEventDisplayProps) => (
  <div>
    {/* Where the day is too narrow, the Groups and trailer wrap under the time */}
    <div className="flex flex-row flex-wrap items-center justify-start">
      <NormalEventTime
        start={event.start ? parseISO(event.start) : null}
        end={event.normal_event_end ? parseISO(event.normal_event_end) : null}
        isHighlighted={event.is_highlighted}
      />
      <div className={cn("flex flex-wrap justify-start items-center")}>
        <MapGroupLetter groups={groups} name={event.name} />
        {eventTrailer?.text && (
          <p className="text-red-500 ml-1 lg:text-xs xl:text-sm sm:ml-[0.1rem] text-[0.5rem] sm:text-[0.55rem] whitespace-nowrap font-number font-semibold text-center">
            {eventTrailer?.text}
          </p>
        )}
      </div>
    </div>
    {description && (
      <p className="text-[0.4rem] xs:text-[0.6rem] sm:text-[0.71rem] font-semibold text-left -mt-[0.2rem]">
        {description}
      </p>
    )}
  </div>
);

export const NormalEvent = ({ event, date }: Props) => {
  const { group: groups, event_trailer: eventTrailer, description, id } = event;
  const start = parseISO(event.start);
  const { filter } = useCalendarFilters();
  const { mutate: deleteEvent } = useDeleteCalendarEvent();

  // show event if it is the same day as the date
  if (!isSameDay(start, date)) {
    return <></>;
  }

  if (!showsTraining(filter, event)) {
    return <></>;
  }

  return (
    <Popover>
      <motion.div
        id="normal-event"
        initial="enter"
        animate="middle"
        exit="exit"
        variants={{
          enter: { opacity: 0 },
          middle: { opacity: 1, transition: { opacity: { duration: 0.2 } } },
          exit: { opacity: 0, x: 300, transition: { duration: 1 } },
        }}
        className="flex flex-col justify-start rounded-lg hover:bg-stone-50"
      >
        <PopoverTrigger className="relative">
          <NormalEventDisplay
            description={description}
            event={event}
            eventTrailer={eventTrailer}
            groups={groups}
          />
        </PopoverTrigger>
        <DeleteEventPopoverContent event={event} deleteEvent={() => deleteEvent({ id })}>
          <NormalEventDisplay
            description={description}
            event={event}
            eventTrailer={eventTrailer}
            groups={groups}
          />
        </DeleteEventPopoverContent>
      </motion.div>
    </Popover>
  );
};
