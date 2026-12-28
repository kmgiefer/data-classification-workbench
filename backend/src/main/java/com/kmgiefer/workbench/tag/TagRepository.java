package com.kmgiefer.workbench.tag;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface TagRepository extends JpaRepository<Tag, Long> {

	/** Reads the join table with SQL, so this package does not need to know about dataset columns. */
	@Query(nativeQuery = true, value = """
			SELECT t.id AS id, t.name AS name, t.color AS color, count(ct.column_id) AS columnCount
			FROM tag t LEFT JOIN column_tag ct ON ct.tag_id = t.id
			GROUP BY t.id
			ORDER BY lower(t.name)
			""")
	List<TagUsage> findAllWithUsage();

	/** Deletes with one statement and lets the database remove assignments. Returns 0 if not found. */
	@Modifying
	@Query("delete from Tag t where t.id = :id")
	int deleteTag(long id);

	interface TagUsage {

		long getId();

		String getName();

		TagColor getColor();

		long getColumnCount();

	}

}
