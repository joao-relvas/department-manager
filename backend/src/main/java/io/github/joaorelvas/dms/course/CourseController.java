package io.github.joaorelvas.dms.course;

import java.util.List;

import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import io.github.joaorelvas.dms.course.dto.CourseDto;
import io.github.joaorelvas.dms.course.service.CourseService;
import io.github.joaorelvas.dms.security.AccessGuard;

@RestController
public class CourseController {
    private final CourseService courseService;
    private final AccessGuard access;

    public CourseController(CourseService courseService, AccessGuard access) {
        this.courseService = courseService;
        this.access = access;
    }

    @GetMapping("/courses")
    public List<CourseDto> getCourses() {
        return courseService.getCourses();
    }

    @GetMapping("/courses/{id}")
    public CourseDto getCourse(@PathVariable Long id) {
        return courseService.getCourse(id);
    }

    @PostMapping("/courses")
    public CourseDto createCourse(@Valid @RequestBody CourseDto courseDto) {
        access.requireAdmin();
        return courseService.saveCourse(null, courseDto);
    }

    @PutMapping("/courses/{id}")
    public CourseDto updateCourse(@PathVariable Long id, @Valid @RequestBody CourseDto courseDto) {
        access.requireAdmin();
        return courseService.saveCourse(id, courseDto);
    }

    @DeleteMapping("/courses/{id}")
    public void deleteCourse(@PathVariable Long id) {
        access.requireAdmin();
        courseService.deleteCourse(id);
    }
}
