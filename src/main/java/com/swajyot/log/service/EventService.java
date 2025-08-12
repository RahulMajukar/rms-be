package com.swajyot.log.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.swajyot.log.dto.CreateEventRequest;
import com.swajyot.log.dto.EventAttendeeDTO;
import com.swajyot.log.dto.EventDTO;
import com.swajyot.log.dto.EventReminderDTO;
import com.swajyot.log.dto.EventStatsDTO;
import com.swajyot.log.model.Event;
import com.swajyot.log.model.EventAttendee;
import com.swajyot.log.model.EventCategory;
import com.swajyot.log.model.EventReminder;
import com.swajyot.log.repository.EventAttendeeRepository;
import com.swajyot.log.repository.EventReminderRepository;
import com.swajyot.log.repository.EventRepository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class EventService {

	private final EventRepository eventRepository;
	private final EventAttendeeRepository attendeeRepository;
	private final EventReminderRepository reminderRepository;

	public List<EventDTO> getAllEvents() {
		log.info("Fetching all events");
		return eventRepository.findAll().stream().map(this::convertToDTO).collect(Collectors.toList());
	}

	public EventDTO getEventById(Long id) {
		log.info("Fetching event with id: {}", id);
		Event event = eventRepository.findById(id)
				.orElseThrow(() -> new RuntimeException("Event not found with id: " + id));
		return convertToDTO(event);
	}

	public List<EventDTO> getEventsByDateRange(LocalDateTime startDate, LocalDateTime endDate) {
		log.info("Fetching events between {} and {}", startDate, endDate);
		return eventRepository.findEventsByDateRange(startDate, endDate).stream().map(this::convertToDTO)
				.collect(Collectors.toList());
	}

	public List<EventDTO> getEventsByCategory(EventCategory category) {
		log.info("Fetching events by category: {}", category);
		return eventRepository.findByCategoryOrderByStartAsc(category).stream().map(this::convertToDTO)
				.collect(Collectors.toList());
	}

	public List<EventDTO> searchEvents(String searchText) {
		log.info("Searching events with text: {}", searchText);
		return eventRepository.searchEvents(searchText).stream().map(this::convertToDTO).collect(Collectors.toList());
	}

	public List<EventDTO> getUpcomingEvents() {
		LocalDateTime now = LocalDateTime.now();
		LocalDateTime nextWeek = now.plusDays(7);
		log.info("Fetching upcoming events from {} to {}", now, nextWeek);
		return eventRepository.findUpcomingEvents(now, nextWeek).stream().map(this::convertToDTO)
				.collect(Collectors.toList());
	}

	public List<EventDTO> getTodayEvents() {
		LocalDateTime today = LocalDateTime.now();
		log.info("Fetching today's events for: {}", today.toLocalDate());
		return eventRepository.findTodayEvents(today).stream().map(this::convertToDTO).collect(Collectors.toList());
	}

	public EventDTO createEvent(CreateEventRequest request, Long userId) {
		log.info("Creating new event: {}", request.getTitle());

		Event event = new Event();
		event.setTitle(request.getTitle());
		event.setDescription(request.getDescription());
		event.setStart(request.getStart());
		event.setEnd(request.getEnd());
		event.setLocation(request.getLocation());
		event.setCategory(request.getCategory());
		event.setPriority(request.getPriority());
		event.setIsAllDay(request.getIsAllDay());
		event.setIsRecurring(request.getIsRecurring());
		event.setCreatedBy(userId);

		Event savedEvent = eventRepository.save(event);

		// Add attendees if provided
		if (request.getAttendees() != null && !request.getAttendees().isEmpty()) {
			List<EventAttendee> attendees = request.getAttendees().stream().map(email -> {
				EventAttendee attendee = new EventAttendee();
				attendee.setEmail(email);
				attendee.setEvent(savedEvent);
				return attendee;
			}).collect(Collectors.toList());
			attendeeRepository.saveAll(attendees);
		}

		// Add reminders if provided
		if (request.getReminders() != null && !request.getReminders().isEmpty()) {
			List<EventReminder> reminders = request.getReminders().stream().map(reminderReq -> {
				EventReminder reminder = new EventReminder();
				reminder.setType(reminderReq.getType());
				reminder.setMinutes(reminderReq.getMinutes());
				reminder.setEvent(savedEvent);
				return reminder;
			}).collect(Collectors.toList());
			reminderRepository.saveAll(reminders);
		}

		return getEventById(savedEvent.getId());
	}

	public EventDTO updateEvent(Long id, CreateEventRequest request, Long userId) {
		log.info("Updating event with id: {}", id);

		Event event = eventRepository.findById(id)
				.orElseThrow(() -> new RuntimeException("Event not found with id: " + id));

		event.setTitle(request.getTitle());
		event.setDescription(request.getDescription());
		event.setStart(request.getStart());
		event.setEnd(request.getEnd());
		event.setLocation(request.getLocation());
		event.setCategory(request.getCategory());
		event.setPriority(request.getPriority());
		event.setIsAllDay(request.getIsAllDay());
		event.setIsRecurring(request.getIsRecurring());

		// Update attendees
		attendeeRepository.deleteByEventId(id);
		if (request.getAttendees() != null && !request.getAttendees().isEmpty()) {
			List<EventAttendee> attendees = request.getAttendees().stream().map(email -> {
				EventAttendee attendee = new EventAttendee();
				attendee.setEmail(email);
				attendee.setEvent(event);
				return attendee;
			}).collect(Collectors.toList());
			attendeeRepository.saveAll(attendees);
		}

		// Update reminders
		reminderRepository.deleteByEventId(id);
		if (request.getReminders() != null && !request.getReminders().isEmpty()) {
			List<EventReminder> reminders = request.getReminders().stream().map(reminderReq -> {
				EventReminder reminder = new EventReminder();
				reminder.setType(reminderReq.getType());
				reminder.setMinutes(reminderReq.getMinutes());
				reminder.setEvent(event);
				return reminder;
			}).collect(Collectors.toList());
			reminderRepository.saveAll(reminders);
		}

		eventRepository.save(event);
		return getEventById(id);
	}

	public void deleteEvent(Long id) {
		log.info("Deleting event with id: {}", id);
		if (!eventRepository.existsById(id)) {
			throw new RuntimeException("Event not found with id: " + id);
		}
		eventRepository.deleteById(id);
	}

	public EventStatsDTO getEventStats() {
		log.info("Calculating event statistics");

		EventStatsDTO stats = new EventStatsDTO();
		stats.setTotal(eventRepository.count());
		stats.setWorkEvents(eventRepository.countByCategory(EventCategory.WORK));
		stats.setPersonalEvents(eventRepository.countByCategory(EventCategory.PERSONAL));
		stats.setHealthEvents(eventRepository.countByCategory(EventCategory.HEALTH));
		stats.setEducationEvents(eventRepository.countByCategory(EventCategory.EDUCATION));
		stats.setUpcomingEvents((long) getUpcomingEvents().size());
		stats.setTodayEvents((long) getTodayEvents().size());

		return stats;
	}

	private EventDTO convertToDTO(Event event) {
		EventDTO dto = new EventDTO();
		dto.setId(event.getId());
		dto.setTitle(event.getTitle());
		dto.setDescription(event.getDescription());
		dto.setStart(event.getStart());
		dto.setEnd(event.getEnd());
		dto.setLocation(event.getLocation());
		dto.setCategory(event.getCategory());
		dto.setPriority(event.getPriority());
		dto.setIsAllDay(event.getIsAllDay());
		dto.setIsRecurring(event.getIsRecurring());
		dto.setCreatedBy(event.getCreatedBy());
		dto.setCreatedAt(event.getCreatedAt());
		dto.setUpdatedAt(event.getUpdatedAt());

		// Convert attendees
		if (event.getAttendees() != null) {
			List<EventAttendeeDTO> attendeeDTOs = event.getAttendees().stream().map(attendee -> {
				EventAttendeeDTO dto1 = new EventAttendeeDTO();
				dto1.setId(attendee.getId());
				dto1.setEmail(attendee.getEmail());
				dto1.setName(attendee.getName());
				dto1.setStatus(attendee.getStatus());
				return dto1;
			}).collect(Collectors.toList());
			dto.setAttendees(attendeeDTOs);
		} else {
			dto.setAttendees(new ArrayList<>());
		}

		// Convert reminders
		if (event.getReminders() != null) {
			List<EventReminderDTO> reminderDTOs = event.getReminders().stream().map(reminder -> {
				EventReminderDTO dto2 = new EventReminderDTO();
				dto2.setId(reminder.getId());
				dto2.setType(reminder.getType());
				dto2.setMinutes(reminder.getMinutes());
				dto2.setIsSent(reminder.getIsSent());
				return dto2;
			}).collect(Collectors.toList());
			dto.setReminders(reminderDTOs);
		} else {
			dto.setReminders(new ArrayList<>());
		}

        return dto;
	}
}
