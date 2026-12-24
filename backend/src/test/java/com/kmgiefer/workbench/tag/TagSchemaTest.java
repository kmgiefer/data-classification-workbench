package com.kmgiefer.workbench.tag;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kmgiefer.workbench.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
class TagSchemaTest {

	@Autowired
	private TagRepository tags;

	@ParameterizedTest
	@EnumSource
	void allowsEveryColor(TagColor color) {
		Tag saved = tags.saveAndFlush(new Tag("gdpr", color));

		assertThat(saved.getId()).isNotNull();
	}

	@ParameterizedTest
	@ValueSource(strings = { "gdpr", "GDPR" })
	void rejectsDuplicateNamesIgnoringCase(String duplicate) {
		tags.saveAndFlush(new Tag("gdpr", TagColor.BLUE));

		assertThatThrownBy(() -> tags.saveAndFlush(new Tag(duplicate, TagColor.RED)))
			.isInstanceOf(DataIntegrityViolationException.class)
			.hasMessageContaining("tag_name_unique");
	}

	@Test
	void rejectsABlankName() {
		assertThatThrownBy(() -> tags.saveAndFlush(new Tag("  ", TagColor.BLUE)))
			.isInstanceOf(DataIntegrityViolationException.class)
			.hasMessageContaining("tag_name_not_blank");
	}

}
