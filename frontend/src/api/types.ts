export type Role = "SUPER_ADMIN" | "ORG_ADMIN" | "COMPANY_SECRETARY" | "EVALUATOR" | "DIRECTOR";
export type UserStatus = "ACTIVE" | "DISABLED";

export interface UserSummary {
  id: string;
  firstName: string;
  lastName: string;
  email: string;
  role: Role;
  status: UserStatus;
  organizationId: string;
  organizationName: string;
  companySecretaryAccess: boolean;
}

export interface CreateUserPayload {
  firstName: string;
  lastName: string;
  email: string;
  role: Role;
}

export interface CreatedUserResponse {
  user: UserSummary;
  temporaryPassword: string;
}

export interface TemporaryPasswordResponse {
  email: string;
  temporaryPassword: string;
}

export interface OrganizationChoice {
  organizationId: string;
  organizationName: string;
}

/**
 * The same email can own a separate account in more than one organisation. If login can't tell
 * which one you mean, `accessToken`/`user` are absent and `organizations` lists the choices —
 * resubmit the login with one of those ids as `organizationId`.
 */
export interface AuthResponse {
  accessToken: string | null;
  user: UserSummary | null;
  organizations: OrganizationChoice[] | null;
}

export interface LoginPayload {
  email: string;
  password: string;
  organizationId?: string;
}

export interface SignupPayload {
  organizationName: string;
  adminFirstName: string;
  adminLastName: string;
  adminEmail: string;
  adminPassword: string;
}

export type DirectorClassification =
  | "CHAIRMAN"
  | "EXECUTIVE_DIRECTOR"
  | "NON_EXECUTIVE_DIRECTOR"
  | "INDEPENDENT_NON_EXECUTIVE_DIRECTOR"
  | "MD_CEO";

export interface BoardSummary {
  id: string;
  name: string;
  effectiveDate: string | null;
  notes: string | null;
}

export interface CreateBoardPayload {
  name: string;
  effectiveDate?: string;
  notes?: string;
}

export interface DirectorSummary {
  id: string;
  boardId: string;
  name: string;
  email: string | null;
  classification: DirectorClassification;
  appointmentDate: string | null;
  termExpirationDate: string | null;
  hasPortalAccess: boolean;
}

export interface InviteDirectorResponse {
  email: string;
  /** Null when this person already had a portal login (e.g. an admin who is also a director) — their
   *  existing account was linked instead of a new one being created, so there's no new password to share. */
  temporaryPassword: string | null;
}

export interface BulkUploadRowError {
  row: number;
  message: string;
}

export interface BulkUploadDirectorsResult {
  created: DirectorSummary[];
  errors: BulkUploadRowError[];
}

export interface DirectorProfilePayload {
  name: string;
  email: string;
  classification: DirectorClassification;
  appointmentDate?: string;
  termExpirationDate?: string;
  reElectionDate?: string;
  dateOfBirth?: string;
  phone?: string;
  address?: string;
  profession?: string;
  qualification?: string;
  experience?: string;
}

export interface CreateDirectorPayload extends DirectorProfilePayload {
  boardId: string;
}

export interface DirectorCvSummary {
  fileName: string;
  contentType: string;
  fileSize: number;
  uploadedAt: string;
}

export interface DirectorCommitteeMembership {
  committeeId: string;
  committeeName: string;
  role: CommitteeMemberRole;
}

export interface DirectorDetail {
  id: string;
  boardId: string;
  name: string;
  email: string | null;
  classification: DirectorClassification;
  appointmentDate: string | null;
  termExpirationDate: string | null;
  reElectionDate: string | null;
  dateOfBirth: string | null;
  phone: string | null;
  address: string | null;
  profession: string | null;
  qualification: string | null;
  experience: string | null;
  hasPortalAccess: boolean;
  cv: DirectorCvSummary | null;
  committees: DirectorCommitteeMembership[];
}

export type CommitteeMemberRole = "CHAIR" | "MEMBER";

export interface CommitteeMemberSummary {
  directorId: string;
  role: CommitteeMemberRole;
}

export interface CommitteeSummary {
  id: string;
  boardId: string;
  name: string;
  meetingFrequency: string | null;
  mandate: string | null;
  members: CommitteeMemberSummary[];
}

export interface CreateCommitteePayload {
  boardId: string;
  name: string;
  meetingFrequency?: string;
  mandate?: string;
}

export type EvaluationType = "BOARD" | "DIRECTOR_PEER" | "COMMITTEE" | "CHAIRMAN";
export type EvaluationStatus = "DRAFT" | "LAUNCHED" | "CLOSED" | "SCORED";
export type RespondentStatus = "INVITED" | "IN_PROGRESS" | "SUBMITTED";
export type ConfidentialityMode = "IDENTIFIED" | "CONFIDENTIAL" | "ANONYMOUS";
export type ResponseType = "RATING_1_5" | "YES_NO" | "YES_NO_PARTIALLY" | "NARRATIVE" | "PERCENTAGE" | "NUMERIC";

export interface EvaluationSummary {
  id: string;
  boardId: string;
  frameworkId: string;
  evaluationType: EvaluationType;
  subjectDirectorId: string | null;
  subjectDirectorName: string | null;
  year: number;
  status: EvaluationStatus;
  startDate: string | null;
  closeDate: string | null;
  /** The deadline respondents are asked to submit by. */
  dueDate: string | null;
  /** Board evaluations only, from scoring onwards. */
  reportStage: ReportStage | null;
  subjectCommitteeId: string | null;
  /** The committee name, or the subject director (peer or Chairman evaluations). */
  subjectName: string | null;
}

export type ReportStage =
  | "EVALUATOR_REVIEW"
  | "DRAFT_REPORT"
  | "QUALITY_REVIEW"
  | "CS_REVIEW"
  | "BOARD_APPROVAL"
  | "FINAL";

export interface ApprovalEvent {
  fromStage: ReportStage;
  fromStageLabel: string;
  toStage: ReportStage;
  toStageLabel: string;
  decision: "APPROVED" | "RETURNED";
  comment: string | null;
  actorName: string;
  createdAt: string;
}

export interface ReportApprovalStatus {
  evaluationId: string;
  year: number;
  stage: ReportStage;
  stageLabel: string;
  stages: { stage: ReportStage; label: string }[];
  history: ApprovalEvent[];
  canApprove: boolean;
  canReturn: boolean;
  commentRequired: boolean;
  approveLabel: string | null;
}

export type NarrativeSection = "EXECUTIVE_SUMMARY" | "BACKGROUND" | "OBJECTIVES" | "SCOPE" | "CONCLUSION";

export interface NarrativeSummary {
  section: NarrativeSection;
  title: string;
  generatedText: string;
  /** Null while the report uses the generated wording. */
  editedText: string | null;
  updatedByName: string | null;
  updatedAt: string | null;
}

export interface ReportNarratives {
  editable: boolean;
  lockedReason: string | null;
  sections: NarrativeSummary[];
}

export interface MyBoardReport {
  evaluationId: string;
  year: number;
  boardName: string;
  stage: ReportStage;
  stageLabel: string;
  awaitingMyApproval: boolean;
}

export interface CreateEvaluationPayload {
  boardId: string;
  evaluationType: EvaluationType;
  subjectDirectorId?: string;
  subjectCommitteeId?: string;
  year: number;
  /** Overrides the organisation's default framework for this evaluation only. */
  frameworkId?: string;
}

export interface RespondentSummary {
  id: string;
  directorId: string;
  directorName: string;
  confidentialityMode: ConfidentialityMode;
  status: RespondentStatus;
  submittedAt: string | null;
}

export interface EvaluationDetail {
  evaluation: EvaluationSummary;
  respondents: RespondentSummary[];
}

export interface AddRespondentPayload {
  directorId: string;
  confidentialityMode: ConfidentialityMode;
}

export interface QuestionSummary {
  id: string;
  dimensionId: string;
  text: string;
  responseType: ResponseType;
  mandatory: boolean;
}

export interface QuestionWithAnswer {
  questionId: string;
  dimensionId: string;
  dimensionName: string | null;
  text: string;
  responseType: ResponseType;
  mandatory: boolean;
  ratingValue: number | null;
  textValue: string | null;
  numericValue: number | null;
}

export interface SaveResponsePayload {
  ratingValue?: number;
  textValue?: string;
  numericValue?: number;
}

export interface MyEvaluationSummary {
  evaluationId: string;
  evaluationType: EvaluationType;
  subjectDirectorName: string | null;
  year: number;
  evaluationStatus: EvaluationStatus;
  myStatus: RespondentStatus;
  totalQuestions: number;
  answeredQuestions: number;
  subjectName: string | null;
}

export type ScoreScopeType =
  | "DIMENSION"
  | "BOARD_OVERALL"
  | "BGEI_CATEGORY"
  | "BGEI_OVERALL"
  | "DIRECTOR_OVERALL"
  | "OVERALL";

export interface DimensionSummary {
  id: string;
  code: string;
  name: string;
  defaultWeightPct: number;
  bgeiCategory: string | null;
}

export interface FrameworkDetail {
  id: string;
  code: string;
  name: string;
  version: string;
  description: string | null;
  /** Content still awaiting review by First Registrars. */
  draft: boolean;
  dimensions: DimensionSummary[];
}

export interface FrameworkOption {
  id: string;
  code: string;
  name: string;
  version: string;
  description: string | null;
  draft: boolean;
  /** The framework the organisation's new evaluations use. */
  selected: boolean;
  dimensionCount: number;
  questionCounts: Partial<Record<EvaluationType, number>>;
}

export interface ScoreRowSummary {
  scopeType: ScoreScopeType;
  dimensionId: string | null;
  dimensionName: string | null;
  bgeiCategory: string | null;
  rawScore: number | null;
  weightedScore: number | null;
  maturityLevel: number | null;
  maturityLabel: string | null;
  bgeiBandLabel: string | null;
}

export type FindingSeverity = "CRITICAL" | "HIGH" | "MEDIUM" | "LOW" | "OBSERVATION";

export interface FindingSummary {
  id: string;
  evaluationId: string;
  dimensionId: string | null;
  dimensionName: string | null;
  description: string;
  severity: FindingSeverity;
  evidence: string | null;
  regulatoryReference: string | null;
  rootCause: string | null;
  riskImplication: string | null;
  createdAt: string;
}

export interface CreateFindingPayload {
  dimensionId?: string;
  description: string;
  severity: FindingSeverity;
  evidence?: string;
  regulatoryReference?: string;
  rootCause?: string;
  riskImplication?: string;
}

export type RecommendationPriority = "HIGH" | "MEDIUM" | "LOW";
export type RecommendationStatus = "OPEN" | "IN_PROGRESS" | "COMPLETED" | "DEFERRED";

export interface RecommendationSummary {
  id: string;
  findingId: string;
  recommendedAction: string;
  responsiblePerson: string | null;
  committeeResponsible: string | null;
  targetDate: string | null;
  priority: RecommendationPriority;
  status: RecommendationStatus;
  createdAt: string;
}

export interface CreateRecommendationPayload {
  recommendedAction: string;
  responsiblePerson?: string;
  committeeResponsible?: string;
  targetDate?: string;
  priority: RecommendationPriority;
  status: RecommendationStatus;
}

export type ActionStatus = "NOT_STARTED" | "IN_PROGRESS" | "COMPLETED";

export interface ActionSummary {
  id: string;
  findingId: string;
  description: string;
  owner: string | null;
  approver: string | null;
  dueDate: string | null;
  status: ActionStatus;
  evidence: string | null;
  closureDate: string | null;
  overdue: boolean;
  createdAt: string;
}

export interface CreateActionPayload {
  description: string;
  owner?: string;
  approver?: string;
  dueDate?: string;
  evidence?: string;
}

export interface UpdateActionPayload {
  description: string;
  owner?: string;
  approver?: string;
  dueDate?: string;
  status: ActionStatus;
  evidence?: string;
}

export interface ActionRegisterRow {
  id: string;
  findingId: string;
  description: string;
  owner: string | null;
  approver: string | null;
  dueDate: string | null;
  status: ActionStatus;
  evidence: string | null;
  closureDate: string | null;
  overdue: boolean;
  createdAt: string;
  evaluationId: string | null;
  evaluationYear: number;
  evaluationType: EvaluationType | null;
  findingDescription: string | null;
  findingSeverity: FindingSeverity | null;
}

export interface AttachmentSummary {
  id: string;
  findingId: string;
  fileName: string;
  contentType: string;
  fileSize: number;
  uploadedByName: string | null;
  createdAt: string;
}

export type NotificationType =
  | "EVALUATION_INVITATION"
  | "EVALUATION_REMINDER"
  | "SUBMISSION_CONFIRMED"
  | "ALL_RESPONSES_SUBMITTED"
  | "ACTION_CLOSED"
  | "ACTIONS_OVERDUE";

export interface NotificationSummary {
  id: string;
  type: NotificationType;
  title: string;
  body: string | null;
  link: string | null;
  read: boolean;
  createdAt: string;
}

export interface ReminderResult {
  remindersSent: number;
  withoutPortalAccess: number;
}

export type RequiredLevel = "LOW" | "MEDIUM" | "HIGH";

export type SkillCoverage = "COVERED" | "UNDERREPRESENTED" | "SINGLE_PERSON_DEPENDENCY" | "CRITICAL_GAP" | "NOT_ASSESSED";

export interface MatrixDirector {
  id: string;
  name: string;
  classification: DirectorClassification;
}

export interface SkillRow {
  id: string;
  name: string;
  requiredLevel: RequiredLevel;
  futureFocus: boolean;
  displayOrder: number;
  ratings: Record<string, number>;
  average: number | null;
  proficientCount: number;
  proficientDirectors: string[];
  coverage: SkillCoverage;
}

export interface SkillsMatrix {
  boardId: string;
  directors: MatrixDirector[];
  skills: SkillRow[];
  coverageCounts: Partial<Record<SkillCoverage, number>>;
}

export interface BenchmarkTarget {
  dimensionId: string | null;
  name: string;
  target: number;
  source: string | null;
  isDefault: boolean;
}

export interface BenchmarkSettings {
  dimensions: BenchmarkTarget[];
  bgei: BenchmarkTarget;
  defaultDimensionTarget: number;
  defaultBgeiTarget: number;
}

export interface BenchmarkPayload {
  target: number;
  source: string | null;
}

/** `dimensionId` is null for the BGEI row, whose values are percentages. */
export interface BenchmarkComparisonRow {
  dimensionId: string | null;
  measure: string;
  actual: number;
  benchmark: number;
  variance: number;
  belowBenchmark: boolean;
  source: string | null;
  defaultBenchmark: boolean;
}

export interface BenchmarkComparison {
  rows: BenchmarkComparisonRow[];
  belowCount: number;
}

export interface SkillPayload {
  name: string;
  requiredLevel: RequiredLevel;
  futureFocus: boolean;
}
