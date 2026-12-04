package edu.niit.rcyc.data.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.niit.rcyc.data.common.ApiResponse;
import edu.niit.rcyc.data.entity.CollectionTask;
import edu.niit.rcyc.data.service.CollectionTaskService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/data/collection-tasks")
@RequiredArgsConstructor
public class CollectionTaskController {

    private final CollectionTaskService collectionTaskService;

    @GetMapping
    public ApiResponse<Page<CollectionTask>> page(@RequestParam(defaultValue = "1") long page,
                                                  @RequestParam(defaultValue = "10") long size) {
        return ApiResponse.ok(collectionTaskService.page(page, size));
    }

    @PostMapping
    public ApiResponse<CollectionTask> create(@RequestBody CollectionTask task) {
        return ApiResponse.ok(collectionTaskService.create(task));
    }

    @PutMapping("/{id}")
    public ApiResponse<CollectionTask> update(@PathVariable("id") Long id,
                                              @RequestBody CollectionTask task) {
        return ApiResponse.ok(collectionTaskService.update(id, task));
    }

    @PostMapping("/{id}/run")
    public ApiResponse<CollectionTask> run(@PathVariable("id") Long id) {
        return ApiResponse.ok(collectionTaskService.runNow(id));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable("id") Long id) {
        collectionTaskService.delete(id);
        return ApiResponse.<Void>ok(null);
    }
}
