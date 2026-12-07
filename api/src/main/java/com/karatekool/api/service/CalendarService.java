package com.karatekool.api.service;

import com.karatekool.api.dto.EventDto;
import com.karatekool.api.dto.GroupDto;
import com.karatekool.api.dto.PresetDto;
import com.karatekool.api.dto.TrailerDto;
import com.karatekool.api.model.ClubGroup;
import com.karatekool.api.model.Event;
import com.karatekool.api.model.EventKind;
import com.karatekool.api.repository.ClubGroupRepository;
import com.karatekool.api.repository.EventRepository;
import com.karatekool.api.repository.PresetRepository;
import com.karatekool.api.repository.TrailerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CalendarService {

    /** Training days are the club's days, not UTC ones */
    static final ZoneId CLUB_ZONE = ZoneId.of("Europe/Tallinn");
    /** No Training lasts longer than this, so the day's last one lasts exactly this long */
    static final Duration MAX_TRAINING_LENGTH = Duration.ofMinutes(90);

    private final EventRepository eventRepository;
    private final ClubGroupRepository groupRepository;
    private final TrailerRepository trailerRepository;
    private final PresetRepository presetRepository;

    public List<EventDto> getEvents(Instant from, Instant to) {
        List<Event> events = eventRepository.findInRange(from, to);

        // Every Training of a day counts, whatever its Groups, so a filtered calendar keeps the same ends
        Map<LocalDate, TreeSet<Instant>> trainingStartsByDay = events.stream()
                .filter(event -> event.getKind() == EventKind.TRAINING)
                .collect(Collectors.groupingBy(
                        event -> LocalDate.ofInstant(event.getStartsAt(), CLUB_ZONE),
                        Collectors.mapping(Event::getStartsAt, Collectors.toCollection(TreeSet::new))));

        return events.stream()
                .map(event -> toDto(event, trainingEnd(event, trainingStartsByDay)))
                .toList();
    }

    /** A Training ends when the day's next one starts, but lasts at most MAX_TRAINING_LENGTH */
    private static Instant trainingEnd(Event event, Map<LocalDate, TreeSet<Instant>> trainingStartsByDay) {
        // A saved end wins, so a single Training could be given its own later on
        if (event.getKind() != EventKind.TRAINING || event.getEndsAt() != null) {
            return event.getEndsAt();
        }
        Instant start = event.getStartsAt();
        Instant longest = start.plus(MAX_TRAINING_LENGTH);
        Instant next = trainingStartsByDay.get(LocalDate.ofInstant(start, CLUB_ZONE)).higher(start);
        return next != null && next.isBefore(longest) ? next : longest;
    }

    public List<GroupDto> getGroups() {
        return groupRepository.findAll(Sort.by("letter")).stream().map(CalendarService::toDto).toList();
    }

    public List<TrailerDto> getTrailers() {
        return trailerRepository.findAll(Sort.by("id")).stream()
                .map(trailer -> new TrailerDto(trailer.getId(), trailer.getText()))
                .toList();
    }

    public List<PresetDto> getPresets() {
        return presetRepository.findAll(Sort.by("title")).stream()
                .map(preset -> new PresetDto(preset.getId(), preset.getTitle()))
                .toList();
    }

    static EventDto toDto(Event event) {
        return toDto(event, event.getEndsAt());
    }

    private static EventDto toDto(Event event, Instant end) {
        return new EventDto(
                event.getId(),
                event.getKind(),
                event.getStartsAt(),
                end,
                event.isHighlighted(),
                event.getDescription(),
                event.getTrailer() == null ? null : new TrailerDto(event.getTrailer().getId(), event.getTrailer().getText()),
                event.getTitle(),
                event.getSubtitle(),
                event.getPreset() == null ? null : new PresetDto(event.getPreset().getId(), event.getPreset().getTitle()),
                event.getGroups().stream()
                        .sorted(Comparator.comparing(ClubGroup::getLetter))
                        .map(CalendarService::toDto)
                        .toList()
        );
    }

    private static GroupDto toDto(ClubGroup group) {
        return new GroupDto(group.getId(), group.getLetter());
    }
}
