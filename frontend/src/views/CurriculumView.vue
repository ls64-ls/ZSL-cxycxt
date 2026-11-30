<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1>课程与专业</h1>
        <p>维护 AI 协同课程体系、知识技能点与项目案例，支撑专业年度动态调整。</p>
      </div>
      <div class="head-actions">
        <el-button :icon="Promotion" @click="openAdviceSubmit">提交课程建议</el-button>
        <el-dropdown trigger="click" @command="handleExport">
          <el-button :loading="exporting">
            <el-icon><Download /></el-icon>
            导出建议报告
            <el-icon class="el-icon--right"><ArrowDown /></el-icon>
          </el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="docx">导出 Word</el-dropdown-item>
              <el-dropdown-item command="pdf">导出 PDF</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </div>

    <div class="stat-grid">
      <div v-for="item in statCards" :key="item.label" class="stat-card">
        <span class="stat-icon" :style="{ background: item.bg, color: item.color }">
          <el-icon :size="18"><component :is="item.icon" /></el-icon>
        </span>
        <div class="stat-body">
          <span class="stat-label">{{ item.label }}</span>
          <strong>{{ item.value }}<small>{{ item.unit }}</small></strong>
        </div>
      </div>
    </div>

    <el-tabs v-model="activeTab" class="curriculum-tabs">
      <el-tab-pane label="课程库" name="courses">
        <div class="course-layout">
          <aside class="panel course-directory">
            <div class="panel-head">
              <div class="panel-title">课程目录</div>
              <el-button v-if="canManage" type="primary" size="small" :icon="Plus" @click="openCourseDialog()">新增</el-button>
            </div>
            <el-input
              v-model="courseKeyword"
              placeholder="搜索课程名称或编码"
              :prefix-icon="Search"
              clearable
              size="small"
              class="course-search"
            />
            <div v-loading="coursesLoading" class="course-list">
              <button
                v-for="course in filteredCourses"
                :key="course.id"
                type="button"
                class="course-item"
                :class="{ active: course.id === selectedCourseId }"
                @click="selectedCourseId = course.id"
              >
                <span class="course-item-name">{{ course.courseName || '未命名课程' }}</span>
                <span class="course-item-meta">
                  <span>{{ course.courseCode || '—' }}</span>
                  <span>{{ course.credit ?? 0 }} 学分</span>
                </span>
              </button>
              <el-empty
                v-if="!coursesLoading && filteredCourses.length === 0"
                :description="courseKeyword ? '未找到匹配课程' : '暂无课程数据'"
                :image-size="70"
              />
            </div>
            <div class="course-count">共 {{ filteredCourses.length }} 门</div>
          </aside>

          <section class="panel course-detail">
            <template v-if="selectedCourse">
              <div class="detail-head">
                <div class="detail-title">
                  <h2>{{ selectedCourse.courseName || '未命名课程' }}</h2>
                  <div class="detail-tags">
                    <el-tag size="small" effect="plain">{{ selectedCourse.courseCode || '无课程编码' }}</el-tag>
                    <el-tag size="small" effect="plain" type="info">{{ selectedCourse.credit ?? 0 }} 学分</el-tag>
                  </div>
                </div>
                <div v-if="canManage" class="head-actions">
                  <el-button size="small" :icon="Edit" @click="openCourseDialog(selectedCourse)">编辑课程</el-button>
                  <el-button size="small" type="danger" plain :icon="Delete" @click="removeCourse(selectedCourse)">删除</el-button>
                </div>
              </div>
              <p class="detail-desc">{{ selectedCourse.description || '暂无课程简介' }}</p>

              <div class="detail-section">
                <div class="detail-section-head">
                  <div class="detail-section-title">技能点明细</div>
                  <div class="head-actions">
                    <span class="panel-sub">共 {{ coursePoints.length }} 个</span>
                    <el-button v-if="canManage" size="small" :icon="Link" @click="openBindDialog">绑定技能点</el-button>
                  </div>
                </div>
                <el-table v-loading="coursePointsLoading" :data="coursePoints" size="small" stripe>
                  <el-table-column prop="pointName" label="技能点" min-width="180">
                    <template #default="{ row }">
                      <span class="strong-text">{{ row.pointName || '—' }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column label="类型" width="90">
                    <template #default="{ row }">
                      <el-tag :type="row.pointType === 'SKILL' ? 'success' : 'primary'" size="small" effect="plain">
                        {{ row.pointType === 'SKILL' ? '技能' : '知识' }}
                      </el-tag>
                    </template>
                  </el-table-column>
                  <el-table-column prop="description" label="描述" min-width="220" show-overflow-tooltip>
                    <template #default="{ row }">{{ row.description || '—' }}</template>
                  </el-table-column>
                  <template #empty>
                    <el-empty description="该课程尚未绑定技能点" :image-size="60" />
                  </template>
                </el-table>
              </div>

              <div class="detail-section">
                <div class="detail-section-head">
                  <div class="detail-section-title">关联项目案例</div>
                  <div class="head-actions">
                    <span class="panel-sub">共 {{ courseCases.length }} 个</span>
                    <el-button v-if="canManage" size="small" :icon="Plus" @click="openCaseDialog(undefined, selectedCourse.id)">新增案例</el-button>
                  </div>
                </div>
                <el-table v-loading="courseCasesLoading" :data="courseCases" size="small" stripe>
                  <el-table-column prop="caseName" label="案例名称" min-width="180">
                    <template #default="{ row }">
                      <span class="strong-text">{{ row.caseName || '未命名案例' }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column label="难度" width="90">
                    <template #default="{ row }">
                      <el-tag :type="difficultyType(row.difficulty)" size="small" effect="plain">{{ difficultyLabel(row.difficulty) }}</el-tag>
                    </template>
                  </el-table-column>
                  <el-table-column label="资源地址" min-width="220">
                    <template #default="{ row }">
                      <a v-if="row.resourceUrl" :href="row.resourceUrl" target="_blank" rel="noopener noreferrer" class="resource-link">
                        {{ row.resourceUrl }}
                      </a>
                      <span v-else class="muted">—</span>
                    </template>
                  </el-table-column>
                  <template #empty>
                    <el-empty description="该课程暂无关联项目案例" :image-size="60" />
                  </template>
                </el-table>
              </div>
            </template>
            <el-empty v-else description="请选择左侧课程查看详情" :image-size="90" />
          </section>
        </div>
      </el-tab-pane>

      <el-tab-pane label="知识技能点" name="points">
        <div class="panel">
          <div class="panel-head">
            <div class="panel-title">知识技能点</div>
            <div class="head-actions">
              <span class="panel-sub">共 {{ knowledgePoints.length }} 个知识点</span>
              <el-button v-if="canManage" type="primary" size="small" :icon="Plus" @click="openPointDialog()">新增知识点</el-button>
            </div>
          </div>
          <el-table v-loading="pointsLoading" :data="knowledgePoints" stripe>
            <el-table-column prop="pointName" label="知识点名称" min-width="200">
              <template #default="{ row }">
                <span class="strong-text">{{ row.pointName || '—' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="类型" width="110">
              <template #default="{ row }">
                <el-tag :type="row.pointType === 'SKILL' ? 'success' : 'primary'" size="small" effect="plain">
                  {{ row.pointType === 'SKILL' ? '技能' : '知识' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="description" label="描述" min-width="360" show-overflow-tooltip>
              <template #default="{ row }">{{ row.description || '—' }}</template>
            </el-table-column>
            <el-table-column v-if="canManage" label="操作" width="130" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" :icon="Edit" @click="openPointDialog(row)">编辑</el-button>
                <el-button link type="danger" :icon="Delete" @click="removePoint(row)">删除</el-button>
              </template>
            </el-table-column>
            <template #empty>
              <el-empty description="暂无知识技能点数据" :image-size="80" />
            </template>
          </el-table>
        </div>
      </el-tab-pane>

      <el-tab-pane label="项目案例" name="cases">
        <div class="panel">
          <div class="panel-head">
            <div class="panel-title">项目案例</div>
            <div class="head-actions">
              <span class="panel-sub">共 {{ projectCases.length }} 个项目案例</span>
              <el-button v-if="canManage" type="primary" size="small" :icon="Plus" @click="openCaseDialog()">新增案例</el-button>
            </div>
          </div>
          <el-table v-loading="casesLoading" :data="projectCases" stripe>
            <el-table-column prop="caseName" label="案例名称" min-width="200">
              <template #default="{ row }">
                <span class="strong-text">{{ row.caseName || '未命名案例' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="关联课程" min-width="170">
              <template #default="{ row }">{{ courseNameOf(row.courseId) || row.courseName || '—' }}</template>
            </el-table-column>
            <el-table-column label="难度" width="100">
              <template #default="{ row }">
                <el-tag :type="difficultyType(row.difficulty)" size="small" effect="plain">{{ difficultyLabel(row.difficulty) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="资源地址" min-width="230">
              <template #default="{ row }">
                <a v-if="row.resourceUrl" :href="row.resourceUrl" target="_blank" rel="noopener noreferrer" class="resource-link">
                  {{ row.resourceUrl }}
                </a>
                <span v-else class="muted">—</span>
              </template>
            </el-table-column>
            <el-table-column v-if="canManage" label="操作" width="130" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" :icon="Edit" @click="openCaseDialog(row)">编辑</el-button>
                <el-button link type="danger" :icon="Delete" @click="removeCase(row)">删除</el-button>
              </template>
            </el-table-column>
            <template #empty>
              <el-empty description="暂无项目案例数据" :image-size="80" />
            </template>
          </el-table>
        </div>
      </el-tab-pane>

      <el-tab-pane label="专业调整建议" name="advice">
        <div class="panel">
          <div class="panel-head">
            <div class="panel-title">专业调整建议</div>
            <div class="head-actions">
              <el-select v-model="adviceStatus" size="small" style="width: 130px" @change="handleAdviceFilter">
                <el-option label="全部状态" value="" />
                <el-option label="待审批" value="PENDING" />
                <el-option label="已通过" value="APPROVED" />
                <el-option label="已驳回" value="REJECTED" />
              </el-select>
              <el-button size="small" :icon="Refresh" :loading="adviceLoading" @click="loadAdvice">刷新</el-button>
              <el-button size="small" type="primary" :icon="Promotion" @click="openAdviceSubmit">提交建议</el-button>
            </div>
          </div>

          <el-table v-loading="adviceLoading" :data="advices" stripe>
            <el-table-column label="建议标题" min-width="230">
              <template #default="{ row }">
                <el-button link type="primary" class="advice-title" @click="openAdviceDetail(row)">{{ row.title }}</el-button>
              </template>
            </el-table-column>
            <el-table-column label="提交人" width="110">
              <template #default="{ row }">{{ row.submitterName || row.submitterId || '—' }}</template>
            </el-table-column>
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="adviceTagType(row.status)" size="small">{{ STATUS_LABELS[row.status] || row.status }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="提交时间" width="145">
              <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
            </el-table-column>
            <el-table-column label="审批人" width="110">
              <template #default="{ row }">{{ row.approverName || row.approverId || '—' }}</template>
            </el-table-column>
            <el-table-column label="审批意见" min-width="200" show-overflow-tooltip>
              <template #default="{ row }">{{ row.comment || '—' }}</template>
            </el-table-column>
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="openAdviceDetail(row)">查看</el-button>
                <el-button
                  v-if="canApprove && row.status === 'PENDING'"
                  link
                  type="success"
                  @click="openApprove(row)"
                >
                  审批
                </el-button>
              </template>
            </el-table-column>
            <template #empty>
              <el-empty description="暂无专业调整建议，教师可提交课程更新建议" :image-size="80" />
            </template>
          </el-table>

          <div class="pager">
            <el-pagination
              v-model:current-page="advicePage"
              v-model:page-size="adviceSize"
              :total="adviceTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              background
              @size-change="handleAdviceSizeChange"
              @current-change="loadAdvice"
            />
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="courseDialogVisible" :title="editingCourseId ? '编辑课程' : '新增课程'" width="520px" destroy-on-close>
      <el-form ref="courseFormRef" :model="courseForm" :rules="courseRules" label-width="88px">
        <el-form-item label="课程编码" prop="courseCode">
          <el-input v-model="courseForm.courseCode" placeholder="如 CS301" maxlength="50" />
        </el-form-item>
        <el-form-item label="课程名称" prop="courseName">
          <el-input v-model="courseForm.courseName" placeholder="请输入课程名称" maxlength="200" />
        </el-form-item>
        <el-form-item label="学分">
          <el-input-number v-model="courseForm.credit" :min="0" :max="20" :step="0.5" :precision="1" />
        </el-form-item>
        <el-form-item label="课程简介">
          <el-input v-model="courseForm.description" type="textarea" :rows="4" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="courseDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingCourse" @click="saveCourse">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="bindDialogVisible" title="绑定技能点" width="560px" destroy-on-close>
      <p class="bind-hint">
        为课程「{{ selectedCourse?.courseName || '未命名课程' }}」选择关联的知识技能点，未勾选的技能点将解除绑定。
      </p>
      <el-select
        v-model="bindForm.pointIds"
        multiple
        filterable
        collapse-tags
        collapse-tags-tooltip
        placeholder="请选择技能点"
        style="width: 100%"
      >
        <el-option
          v-for="point in knowledgePoints"
          :key="point.id"
          :label="point.pointName || `技能点 ${point.id}`"
          :value="point.id"
        />
      </el-select>
      <template #footer>
        <el-button @click="bindDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="binding" @click="saveBind">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="pointDialogVisible" :title="editingPointId ? '编辑知识点' : '新增知识点'" width="520px" destroy-on-close>
      <el-form ref="pointFormRef" :model="pointForm" :rules="pointRules" label-width="88px">
        <el-form-item label="名称" prop="pointName">
          <el-input v-model="pointForm.pointName" placeholder="请输入知识技能点名称" maxlength="200" />
        </el-form-item>
        <el-form-item label="类型">
          <el-radio-group v-model="pointForm.pointType">
            <el-radio-button value="KNOWLEDGE">知识</el-radio-button>
            <el-radio-button value="SKILL">技能</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="pointForm.description" type="textarea" :rows="4" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pointDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingPoint" @click="savePoint">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="caseDialogVisible" :title="editingCaseId ? '编辑案例' : '新增案例'" width="540px" destroy-on-close>
      <el-form ref="caseFormRef" :model="caseForm" :rules="caseRules" label-width="88px">
        <el-form-item label="案例名称" prop="caseName">
          <el-input v-model="caseForm.caseName" placeholder="请输入项目案例名称" maxlength="200" />
        </el-form-item>
        <el-form-item label="关联课程">
          <el-select v-model="caseForm.courseId" placeholder="请选择课程" clearable style="width: 100%">
            <el-option v-for="course in courses" :key="course.id" :label="course.courseName || `课程 ${course.id}`" :value="course.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="难度">
          <el-select v-model="caseForm.difficulty" style="width: 100%">
            <el-option label="基础" value="EASY" />
            <el-option label="进阶" value="MEDIUM" />
            <el-option label="综合" value="HARD" />
          </el-select>
        </el-form-item>
        <el-form-item label="资源地址">
          <el-input v-model="caseForm.resourceUrl" placeholder="https://" maxlength="500" />
        </el-form-item>
        <el-form-item label="案例简介">
          <el-input v-model="caseForm.description" type="textarea" :rows="3" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="caseDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingCase" @click="saveCase">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="adviceDialogVisible" title="提交课程更新建议" width="560px" destroy-on-close>
      <el-form ref="adviceFormRef" :model="adviceForm" :rules="adviceRules" label-width="80px">
        <el-form-item label="建议标题" prop="title">
          <el-input v-model="adviceForm.title" placeholder="请简要描述建议主题" maxlength="200" />
        </el-form-item>
        <el-form-item label="建议内容" prop="content">
          <el-input
            v-model="adviceForm.content"
            type="textarea"
            :rows="6"
            maxlength="1000"
            show-word-limit
            placeholder="请说明数据依据、课程更新内容与预期效果…"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="adviceDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submittingAdvice" @click="submitAdvice">提交建议</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="approveDialogVisible" title="审批课程更新建议" width="560px" destroy-on-close>
      <div v-if="currentAdvice" class="approve-advice">
        <span class="muted">建议标题</span>
        <strong>{{ currentAdvice.title }}</strong>
      </div>
      <el-form label-width="80px">
        <el-form-item label="审批结果">
          <el-radio-group v-model="approveForm.decision">
            <el-radio-button value="APPROVED">通过</el-radio-button>
            <el-radio-button value="REJECTED">驳回</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="审批意见" required>
          <el-input
            v-model="approveForm.comment"
            type="textarea"
            :rows="4"
            maxlength="500"
            show-word-limit
            placeholder="请填写审批意见，作为过程追溯依据"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="approveDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="approving" @click="submitApprove">提交审批</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="detailVisible" title="建议详情" width="620px">
      <template v-if="detailAdvice">
        <div class="advice-detail-head">
          <h3>{{ detailAdvice.title }}</h3>
          <el-tag :type="adviceTagType(detailAdvice.status)" size="small">{{ STATUS_LABELS[detailAdvice.status] || detailAdvice.status }}</el-tag>
        </div>
        <el-descriptions :column="2" border size="small" class="advice-desc">
          <el-descriptions-item label="提交人">{{ detailAdvice.submitterName || detailAdvice.submitterId || '—' }}</el-descriptions-item>
          <el-descriptions-item label="提交时间">{{ formatDateTime(detailAdvice.createdAt) }}</el-descriptions-item>
          <el-descriptions-item label="审批人">{{ detailAdvice.approverName || detailAdvice.approverId || '—' }}</el-descriptions-item>
          <el-descriptions-item label="审批时间">{{ formatDateTime(detailAdvice.approvedAt) }}</el-descriptions-item>
        </el-descriptions>
        <div class="advice-content">
          <div class="section-title">建议内容</div>
          <p>{{ detailAdvice.content || '暂无内容' }}</p>
        </div>
        <div class="advice-content">
          <div class="section-title">审批意见</div>
          <p>{{ detailAdvice.comment || '暂无审批意见' }}</p>
        </div>
      </template>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import {
  ArrowDown,
  Collection,
  Delete,
  Document,
  Download,
  Edit,
  Files,
  Link,
  Plus,
  Promotion,
  Reading,
  Refresh,
  Search
} from '@element-plus/icons-vue'
import {
  approveAdvice,
  bindCoursePoints,
  createAdvice,
  createCourse,
  createKnowledgePoint,
  createProjectCase,
  deleteCourse,
  deleteKnowledgePoint,
  deleteProjectCase,
  exportAdviceReport,
  fetchAdvice,
  fetchCoursePoints,
  fetchCourses,
  fetchCurriculumStats,
  fetchKnowledgePoints,
  fetchProjectCases,
  updateCourse,
  updateKnowledgePoint,
  updateProjectCase
} from '@/api/curriculum'
import { useAuthStore } from '@/stores/auth'
import { STATUS_LABELS } from '@/utils/constants'
import { formatDateTime } from '@/utils/format'
import type {
  AdviceItem,
  Course,
  CurriculumStats,
  KnowledgePoint,
  ProjectCase
} from '@/types'

const auth = useAuthStore()
const canManage = computed(() => auth.hasRole(['MAJOR_LEADER', 'SYS_ADMIN']))
const canApprove = computed(() => auth.hasRole(['MAJOR_LEADER']))

const route = useRoute()
const activeTab = ref('courses')
const TAB_NAMES = ['courses', 'points', 'cases', 'advice']

/**
 * 支持从导航「专业调整建议」直达：/curriculum?tab=advice
 */
function syncTabFromQuery(): void {
  const tab = route.query.tab
  if (typeof tab === 'string' && TAB_NAMES.includes(tab)) {
    activeTab.value = tab
  }
}

watch(() => route.query.tab, syncTabFromQuery)
const exporting = ref(false)
const stats = ref<CurriculumStats | null>(null)

const courses = ref<Course[]>([])
const coursesLoading = ref(false)
const knowledgePoints = ref<KnowledgePoint[]>([])
const pointsLoading = ref(false)
const projectCases = ref<ProjectCase[]>([])
const casesLoading = ref(false)

const courseKeyword = ref('')
const selectedCourseId = ref<number | null>(null)
const coursePoints = ref<KnowledgePoint[]>([])
const coursePointsLoading = ref(false)
const courseCases = ref<ProjectCase[]>([])
const courseCasesLoading = ref(false)

const advices = ref<AdviceItem[]>([])
const adviceLoading = ref(false)
const advicePage = ref(1)
const adviceSize = ref(10)
const adviceTotal = ref(0)
const adviceStatus = ref('')

const courseDialogVisible = ref(false)
const editingCourseId = ref<number | null>(null)
const savingCourse = ref(false)
const bindDialogVisible = ref(false)
const binding = ref(false)
const bindForm = reactive<{ pointIds: number[] }>({ pointIds: [] })
const courseFormRef = ref<FormInstance>()
const courseForm = reactive<{ courseCode: string; courseName: string; credit: number; description: string }>({
  courseCode: '',
  courseName: '',
  credit: 2,
  description: ''
})

const pointDialogVisible = ref(false)
const editingPointId = ref<number | null>(null)
const savingPoint = ref(false)
const pointFormRef = ref<FormInstance>()
const pointForm = reactive<{ pointName: string; pointType: string; description: string }>({
  pointName: '',
  pointType: 'KNOWLEDGE',
  description: ''
})

const caseDialogVisible = ref(false)
const editingCaseId = ref<number | null>(null)
const savingCase = ref(false)
const caseFormRef = ref<FormInstance>()
const caseForm = reactive<{
  caseName: string
  courseId: number | undefined
  difficulty: string
  resourceUrl: string
  description: string
}>({
  caseName: '',
  courseId: undefined,
  difficulty: 'MEDIUM',
  resourceUrl: '',
  description: ''
})

const adviceDialogVisible = ref(false)
const submittingAdvice = ref(false)
const adviceFormRef = ref<FormInstance>()
const adviceForm = reactive({ title: '', content: '' })

const approveDialogVisible = ref(false)
const approving = ref(false)
const currentAdvice = ref<AdviceItem | null>(null)
const approveForm = reactive<{ decision: 'APPROVED' | 'REJECTED'; comment: string }>({
  decision: 'APPROVED',
  comment: ''
})

const detailVisible = ref(false)
const detailAdvice = ref<AdviceItem | null>(null)

const courseRules: FormRules = {
  courseCode: [{ required: true, message: '请输入课程编码', trigger: 'blur' }],
  courseName: [{ required: true, message: '请输入课程名称', trigger: 'blur' }]
}

const pointRules: FormRules = {
  pointName: [{ required: true, message: '请输入知识点名称', trigger: 'blur' }]
}

const caseRules: FormRules = {
  caseName: [{ required: true, message: '请输入案例名称', trigger: 'blur' }]
}

const adviceRules: FormRules = {
  title: [{ required: true, message: '请输入建议标题', trigger: 'blur' }],
  content: [{ required: true, message: '请输入建议内容', trigger: 'blur' }]
}

function statValue(keys: string[], fallback: number): number {
  for (const key of keys) {
    const value = stats.value?.[key]
    if (typeof value === 'number') return value
  }
  return fallback
}

const statCards = computed(() => [
  {
    label: '课程数量',
    value: statValue(['courseCount', 'courseNum', 'courses'], courses.value.length),
    unit: ' 门',
    icon: Reading,
    color: '#0e7c86',
    bg: 'rgba(14,124,134,.1)'
  },
  {
    label: '知识技能点',
    value: statValue(['knowledgePointCount', 'pointCount', 'knowledgePoints'], knowledgePoints.value.length),
    unit: ' 个',
    icon: Collection,
    color: '#1e88e5',
    bg: 'rgba(30,136,229,.1)'
  },
  {
    label: '项目案例',
    value: statValue(['projectCaseCount', 'caseCount', 'projectCases'], projectCases.value.length),
    unit: ' 个',
    icon: Files,
    color: '#12b5a5',
    bg: 'rgba(18,181,165,.12)'
  },
  {
    label: '待审批建议',
    value: statValue(['pendingAdviceCount', 'pendingCount', 'advicePending'], advices.value.filter((item) => item.status === 'PENDING').length),
    unit: ' 条',
    icon: Document,
    color: '#f59e0b',
    bg: 'rgba(245,158,11,.14)'
  }
])

const courseMap = computed(() => {
  const map = new Map<number, string>()
  courses.value.forEach((course) => {
    map.set(course.id, course.courseName || course.courseCode || `课程 ${course.id}`)
  })
  return map
})

const filteredCourses = computed(() => {
  const keyword = courseKeyword.value.trim().toLowerCase()
  if (!keyword) return courses.value
  return courses.value.filter((course) =>
    [course.courseName, course.courseCode].some((value) => (value ?? '').toLowerCase().includes(keyword))
  )
})

const selectedCourse = computed(
  () => courses.value.find((course) => course.id === selectedCourseId.value) ?? null
)

watch(selectedCourseId, (courseId) => {
  if (courseId === null) {
    coursePoints.value = []
    courseCases.value = []
    return
  }
  void loadCourseDetail(courseId)
})

function courseNameOf(courseId?: number): string {
  if (courseId === undefined || courseId === null) return ''
  return courseMap.value.get(courseId) ?? ''
}

function difficultyLabel(difficulty?: string): string {
  if (difficulty === 'EASY' || difficulty === '初级') return '基础'
  if (difficulty === 'HARD' || difficulty === '高级') return '综合'
  if (difficulty === 'MEDIUM' || difficulty === '中级') return '进阶'
  return difficulty || '—'
}

function difficultyType(difficulty?: string): 'success' | 'warning' | 'danger' | 'info' {
  if (difficulty === 'EASY') return 'success'
  if (difficulty === 'HARD') return 'danger'
  if (difficulty === 'MEDIUM') return 'warning'
  return 'info'
}

function adviceTagType(status: string): 'success' | 'danger' | 'warning' | 'info' {
  if (status === 'APPROVED') return 'success'
  if (status === 'REJECTED') return 'danger'
  if (status === 'PENDING') return 'warning'
  return 'info'
}

async function loadStats(): Promise<void> {
  try {
    stats.value = await fetchCurriculumStats()
  } catch {
    stats.value = null
  }
}

async function loadCourses(): Promise<void> {
  coursesLoading.value = true
  try {
    const result = await fetchCourses()
    courses.value = Array.isArray(result) ? result : []
  } catch {
    courses.value = []
  } finally {
    coursesLoading.value = false
  }
  if (!courses.value.some((course) => course.id === selectedCourseId.value)) {
    selectedCourseId.value = courses.value.length ? courses.value[0].id : null
  }
}

async function loadCourseDetail(courseId: number): Promise<void> {
  coursePointsLoading.value = true
  courseCasesLoading.value = true
  try {
    const [points, cases] = await Promise.all([fetchCoursePoints(courseId), fetchProjectCases(courseId)])
    if (selectedCourseId.value !== courseId) return
    coursePoints.value = Array.isArray(points) ? points : []
    courseCases.value = Array.isArray(cases) ? cases : []
  } catch {
    if (selectedCourseId.value === courseId) {
      coursePoints.value = []
      courseCases.value = []
    }
  } finally {
    coursePointsLoading.value = false
    courseCasesLoading.value = false
  }
}

async function reloadCourseCases(courseId: number): Promise<void> {
  courseCasesLoading.value = true
  try {
    const result = await fetchProjectCases(courseId)
    if (selectedCourseId.value === courseId) {
      courseCases.value = Array.isArray(result) ? result : []
    }
  } catch {
    if (selectedCourseId.value === courseId) courseCases.value = []
  } finally {
    courseCasesLoading.value = false
  }
}

async function loadPoints(): Promise<void> {
  pointsLoading.value = true
  try {
    const result = await fetchKnowledgePoints()
    knowledgePoints.value = Array.isArray(result) ? result : []
  } catch {
    knowledgePoints.value = []
  } finally {
    pointsLoading.value = false
  }
}

async function loadCases(): Promise<void> {
  casesLoading.value = true
  try {
    const result = await fetchProjectCases()
    projectCases.value = Array.isArray(result) ? result : []
  } catch {
    projectCases.value = []
  } finally {
    casesLoading.value = false
  }
}

async function loadAdvice(): Promise<void> {
  adviceLoading.value = true
  try {
    const result = await fetchAdvice({
      page: advicePage.value,
      size: adviceSize.value,
      status: adviceStatus.value || undefined
    })
    if (Array.isArray(result)) {
      advices.value = result
      adviceTotal.value = result.length
    } else {
      advices.value = Array.isArray(result?.records) ? result.records : []
      adviceTotal.value = result?.total ?? advices.value.length
    }
  } catch {
    advices.value = []
    adviceTotal.value = 0
  } finally {
    adviceLoading.value = false
  }
}

function handleAdviceFilter(): void {
  advicePage.value = 1
  loadAdvice()
}

function handleAdviceSizeChange(): void {
  advicePage.value = 1
  loadAdvice()
}

function resetCourseForm(): void {
  editingCourseId.value = null
  courseForm.courseCode = ''
  courseForm.courseName = ''
  courseForm.credit = 2
  courseForm.description = ''
}

function openCourseDialog(row?: Course): void {
  if (row) {
    editingCourseId.value = row.id
    courseForm.courseCode = row.courseCode ?? ''
    courseForm.courseName = row.courseName ?? ''
    courseForm.credit = row.credit ?? 2
    courseForm.description = row.description ?? ''
  } else {
    resetCourseForm()
  }
  courseDialogVisible.value = true
}

async function saveCourse(): Promise<void> {
  if (!courseFormRef.value) return
  const valid = await courseFormRef.value.validate().catch(() => false)
  if (!valid) return
  savingCourse.value = true
  try {
    const payload = {
      courseCode: courseForm.courseCode,
      courseName: courseForm.courseName,
      credit: courseForm.credit,
      description: courseForm.description
    }
    let targetId: number | null = editingCourseId.value
    if (editingCourseId.value) {
      const updated = await updateCourse(editingCourseId.value, payload)
      targetId = updated?.id ?? editingCourseId.value
    } else {
      const created = await createCourse(payload)
      targetId = created?.id ?? null
    }
    ElMessage.success('课程已保存')
    courseDialogVisible.value = false
    if (targetId) selectedCourseId.value = targetId
    await Promise.all([loadCourses(), loadStats()])
  } catch {
    /* 全局提示 */
  } finally {
    savingCourse.value = false
  }
}

async function removeCourse(row: Course): Promise<void> {
  try {
    await ElMessageBox.confirm(`确认删除课程「${row.courseName || row.id}」？`, '删除课程', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await deleteCourse(row.id)
    ElMessage.success('课程已删除')
    if (selectedCourseId.value === row.id) selectedCourseId.value = null
    await Promise.all([loadCourses(), loadStats()])
  } catch {
    /* 取消或失败 */
  }
}

function openBindDialog(): void {
  if (!selectedCourse.value) return
  bindForm.pointIds = coursePoints.value.map((point) => point.id)
  bindDialogVisible.value = true
}

async function saveBind(): Promise<void> {
  if (!selectedCourse.value) return
  const courseId = selectedCourse.value.id
  binding.value = true
  try {
    const result = await bindCoursePoints(courseId, bindForm.pointIds)
    if (selectedCourseId.value === courseId) {
      coursePoints.value = Array.isArray(result) ? result : []
    }
    bindDialogVisible.value = false
    ElMessage.success('技能点已绑定')
  } catch {
    /* 全局提示 */
  } finally {
    binding.value = false
  }
}

function resetPointForm(): void {
  editingPointId.value = null
  pointForm.pointName = ''
  pointForm.pointType = 'KNOWLEDGE'
  pointForm.description = ''
}

function openPointDialog(row?: KnowledgePoint): void {
  if (row) {
    editingPointId.value = row.id
    pointForm.pointName = row.pointName ?? ''
    pointForm.pointType = row.pointType ?? 'KNOWLEDGE'
    pointForm.description = row.description ?? ''
  } else {
    resetPointForm()
  }
  pointDialogVisible.value = true
}

async function savePoint(): Promise<void> {
  if (!pointFormRef.value) return
  const valid = await pointFormRef.value.validate().catch(() => false)
  if (!valid) return
  savingPoint.value = true
  try {
    const payload = {
      pointName: pointForm.pointName,
      pointType: pointForm.pointType,
      description: pointForm.description
    }
    if (editingPointId.value) {
      await updateKnowledgePoint(editingPointId.value, payload)
    } else {
      await createKnowledgePoint(payload)
    }
    ElMessage.success('知识技能点已保存')
    pointDialogVisible.value = false
    await Promise.all([loadPoints(), loadStats()])
  } catch {
    /* 全局提示 */
  } finally {
    savingPoint.value = false
  }
}

async function removePoint(row: KnowledgePoint): Promise<void> {
  try {
    await ElMessageBox.confirm(`确认删除知识点「${row.pointName || row.id}」？`, '删除知识点', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await deleteKnowledgePoint(row.id)
    ElMessage.success('知识点已删除')
    await Promise.all([loadPoints(), loadStats()])
  } catch {
    /* 取消或失败 */
  }
}

function resetCaseForm(): void {
  editingCaseId.value = null
  caseForm.caseName = ''
  caseForm.courseId = undefined
  caseForm.difficulty = 'MEDIUM'
  caseForm.resourceUrl = ''
  caseForm.description = ''
}

function openCaseDialog(row?: ProjectCase, presetCourseId?: number): void {
  if (row) {
    editingCaseId.value = row.id
    caseForm.caseName = row.caseName ?? ''
    caseForm.courseId = row.courseId
    caseForm.difficulty = row.difficulty ?? 'MEDIUM'
    caseForm.resourceUrl = row.resourceUrl ?? ''
    caseForm.description = row.description ?? ''
  } else {
    resetCaseForm()
    caseForm.courseId = presetCourseId
  }
  caseDialogVisible.value = true
}

async function saveCase(): Promise<void> {
  if (!caseFormRef.value) return
  const valid = await caseFormRef.value.validate().catch(() => false)
  if (!valid) return
  savingCase.value = true
  try {
    const payload = {
      caseName: caseForm.caseName,
      courseId: caseForm.courseId,
      difficulty: caseForm.difficulty,
      resourceUrl: caseForm.resourceUrl,
      description: caseForm.description
    }
    if (editingCaseId.value) {
      await updateProjectCase(editingCaseId.value, payload)
    } else {
      await createProjectCase(payload)
    }
    ElMessage.success('项目案例已保存')
    caseDialogVisible.value = false
    await Promise.all([loadCases(), loadStats()])
    if (selectedCourseId.value) await reloadCourseCases(selectedCourseId.value)
  } catch {
    /* 全局提示 */
  } finally {
    savingCase.value = false
  }
}

async function removeCase(row: ProjectCase): Promise<void> {
  try {
    await ElMessageBox.confirm(`确认删除案例「${row.caseName || row.id}」？`, '删除项目案例', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await deleteProjectCase(row.id)
    ElMessage.success('项目案例已删除')
    await Promise.all([loadCases(), loadStats()])
    if (selectedCourseId.value) await reloadCourseCases(selectedCourseId.value)
  } catch {
    /* 取消或失败 */
  }
}

function openAdviceSubmit(): void {
  adviceForm.title = ''
  adviceForm.content = ''
  adviceDialogVisible.value = true
}

async function submitAdvice(): Promise<void> {
  if (!adviceFormRef.value) return
  const valid = await adviceFormRef.value.validate().catch(() => false)
  if (!valid) return
  submittingAdvice.value = true
  try {
    await createAdvice({ title: adviceForm.title, content: adviceForm.content })
    ElMessage.success('建议已提交，等待专业负责人审批')
    adviceDialogVisible.value = false
    adviceStatus.value = 'PENDING'
    advicePage.value = 1
    await Promise.all([loadAdvice(), loadStats()])
  } catch {
    /* 全局提示 */
  } finally {
    submittingAdvice.value = false
  }
}

function openAdviceDetail(row: AdviceItem): void {
  detailAdvice.value = row
  detailVisible.value = true
}

function openApprove(row: AdviceItem): void {
  currentAdvice.value = row
  approveForm.decision = 'APPROVED'
  approveForm.comment = ''
  approveDialogVisible.value = true
}

async function submitApprove(): Promise<void> {
  if (!currentAdvice.value) return
  if (!approveForm.comment.trim()) {
    ElMessage.warning('请填写审批意见')
    return
  }
  approving.value = true
  try {
    await approveAdvice(currentAdvice.value.id, {
      decision: approveForm.decision,
      comment: approveForm.comment.trim()
    })
    ElMessage.success('审批已提交')
    approveDialogVisible.value = false
    await Promise.all([loadAdvice(), loadStats()])
  } catch {
    /* 全局提示 */
  } finally {
    approving.value = false
  }
}

async function handleExport(format: string): Promise<void> {
  exporting.value = true
  try {
    await exportAdviceReport(format === 'pdf' ? 'pdf' : 'docx')
    ElMessage.success('建议报告已开始下载')
  } catch {
    /* downloadFile 已提示 */
  } finally {
    exporting.value = false
  }
}

onMounted(() => {
  syncTabFromQuery()
  void loadStats()
  void loadCourses()
  void loadPoints()
  void loadCases()
  void loadAdvice()
})
</script>

<style scoped>
.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.stat-card {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 16px 18px;
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-sm);
}

.stat-icon {
  width: 42px;
  height: 42px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex: 0 0 42px;
}

.stat-body {
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
}

.stat-label {
  font-size: 12px;
  color: var(--ink-500);
}

.stat-body strong {
  font-size: 22px;
  color: var(--ink-900);
  font-variant-numeric: tabular-nums;
}

.stat-body small {
  font-size: 12px;
  font-weight: 500;
  color: var(--ink-400);
}

.curriculum-tabs :deep(.el-tabs__header) {
  margin-bottom: 14px;
}

.curriculum-tabs :deep(.el-tabs__item) {
  font-size: 14px;
}

.strong-text {
  font-weight: 600;
  color: var(--ink-900);
}

.resource-link {
  display: inline-block;
  max-width: 100%;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
  vertical-align: bottom;
}

.advice-title {
  font-weight: 600;
  text-align: left;
}

.approve-advice {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 12px 14px;
  margin-bottom: 16px;
  border-radius: 10px;
  background: #f7fafc;
  font-size: 13px;
}

.advice-detail-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}

.advice-detail-head h3 {
  margin: 0;
  font-size: 17px;
  color: var(--ink-900);
}

.advice-desc {
  margin-bottom: 18px;
}

.advice-content {
  margin-top: 14px;
}

.advice-content p {
  margin: 0;
  padding: 12px 14px;
  background: #f8fbfe;
  border-radius: 10px;
  font-size: 13px;
  line-height: 1.9;
  color: var(--ink-700);
  white-space: pre-wrap;
}

.section-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-700);
  margin-bottom: 8px;
}

.course-layout {
  display: grid;
  grid-template-columns: 280px minmax(0, 1fr);
  gap: 16px;
  align-items: start;
}

.course-search {
  margin-bottom: 12px;
}

.course-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
  max-height: 520px;
  overflow-y: auto;
}

.course-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 10px 12px;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: var(--surface);
  text-align: left;
  cursor: pointer;
  font: inherit;
  transition: border-color 0.18s, background 0.18s, box-shadow 0.18s;
}

.course-item:hover {
  border-color: rgba(14, 124, 134, 0.45);
}

.course-item.active {
  border-color: var(--brand);
  background: rgba(14, 124, 134, 0.08);
  box-shadow: inset 3px 0 0 var(--brand);
}

.course-item-name {
  font-size: 14px;
  font-weight: 600;
  color: var(--ink-900);
}

.course-item-meta {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  font-size: 12px;
  color: var(--ink-500);
}

.course-count {
  margin-top: 10px;
  font-size: 12px;
  color: var(--ink-500);
  text-align: right;
}

.course-detail {
  min-height: 420px;
}

.detail-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.detail-title h2 {
  margin: 0 0 8px;
  font-size: 20px;
  color: var(--ink-900);
}

.detail-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.detail-desc {
  margin: 12px 0 0;
  padding: 12px 14px;
  background: #f8fbfe;
  border-radius: 10px;
  font-size: 13px;
  line-height: 1.8;
  color: var(--ink-700);
}

.detail-section {
  margin-top: 22px;
}

.detail-section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 10px;
}

.detail-section-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--ink-900);
}

.bind-hint {
  margin: 0 0 12px;
  font-size: 13px;
  line-height: 1.7;
  color: var(--ink-500);
}

@media (max-width: 1100px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 900px) {
  .course-layout {
    grid-template-columns: minmax(0, 1fr);
  }

  .course-list {
    max-height: 260px;
  }
}

@media (max-width: 640px) {
  .stat-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
