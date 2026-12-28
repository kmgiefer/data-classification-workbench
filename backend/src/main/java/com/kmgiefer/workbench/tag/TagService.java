package com.kmgiefer.workbench.tag;

import java.util.Collection;
import java.util.List;
import java.util.Set;

import com.kmgiefer.workbench.common.ConflictException;
import com.kmgiefer.workbench.common.InvalidRequestException;
import com.kmgiefer.workbench.common.NotFoundException;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class TagService {

	private final TagRepository tags;

	TagService(TagRepository tags) {
		this.tags = tags;
	}

	public List<TagUsageResponse> list() {
		return tags.findAllWithUsage()
			.stream()
			.map(tag -> new TagUsageResponse(tag.getId(), tag.getName(), tag.getColor(), tag.getColumnCount()))
			.toList();
	}

	@Transactional
	public TagResponse create(TagRequest request) {
		return save(new Tag(request.name(), request.color()));
	}

	@Transactional
	public TagResponse update(long id, TagRequest request) {
		Tag tag = tags.findById(id).orElseThrow(() -> new NotFoundException("Tag", id));
		tag.change(request.name(), request.color());
		return save(tag);
	}

	@Transactional
	public void delete(long id) {
		if (tags.deleteTag(id) == 0) {
			throw new NotFoundException("Tag", id);
		}
	}

	/** Finds every requested tag, or fails if any does not exist. */
	public List<Tag> getAll(Collection<Long> tagIds) {
		Set<Long> ids = Set.copyOf(tagIds);
		List<Tag> found = tags.findAllById(ids);
		if (found.size() < ids.size()) {
			throw new InvalidRequestException("tagIds", "contains a tag that does not exist");
		}
		return found;
	}

	/**
	 * Relies on the unique index to detect a duplicate name. Checking first would still let two
	 * simultaneous requests through.
	 */
	private TagResponse save(Tag tag) {
		String name = tag.getName();
		try {
			return TagResponse.from(tags.saveAndFlush(tag));
		}
		catch (DataIntegrityViolationException ex) {
			if (ex.getCause() instanceof ConstraintViolationException violation
					&& "tag_name_unique".equals(violation.getConstraintName())) {
				throw new ConflictException("A tag named '%s' already exists.".formatted(name));
			}
			throw ex;
		}
	}

}
