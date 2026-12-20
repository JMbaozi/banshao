export type DishStatus = "signature" | "experiment" | "remake" | "archived";
export type VersionOutcome = "untested" | "success" | "partial" | "failed";
export type Equipment =
  | "stove"
  | "microwave"
  | "oven"
  | "air_fryer"
  | "no_cook"
  | "other";

export interface User {
  id: string;
  nickname: string;
  email: string;
}

export interface SpaceSummary {
  id: string;
  name: string;
  role: "owner" | "member";
  joined_at: string;
  member_count: number;
  updated_at: string;
}

export interface SpaceMember {
  user_id: string;
  nickname: string;
  email: string;
  role: "owner" | "member";
  joined_at: string;
}

export interface SpaceDetail extends Omit<SpaceSummary, "role" | "joined_at"> {
  owner_id: string;
  members: SpaceMember[];
  created_at: string;
}

export interface MeResponse {
  user: User;
  spaces: SpaceSummary[];
}

export interface Tasting {
  id: string;
  version_id: string;
  user_id: string;
  nickname: string;
  score: number;
  would_repeat: boolean | null;
  note: string | null;
  is_me: boolean;
  updated_at: string;
}

export interface Ingredient {
  name: string;
  amount?: string | null;
  unit?: string | null;
  note?: string | null;
}

export interface Step {
  text: string;
  duration_min?: number | null;
  tip?: string | null;
}

export interface EquipmentParam {
  equipment: Equipment;
  setting: string;
}

export interface MediaAsset {
  id: string;
  url: string;
  thumb_url: string;
  width: number;
  height: number;
  mime_type: string;
  byte_size: number;
  created_at: string;
}

export interface VersionSummary {
  id: string;
  dish_id: string;
  version_no: number;
  version_title: string | null;
  source_type: "original" | "adapted";
  source_name: string | null;
  change_summary: string;
  outcome: VersionOutcome;
  equipment: Equipment[];
  time_minutes: number | null;
  servings: number | null;
  cover_url: string | null;
  created_by: { id: string; nickname: string };
  based_on_version_id: string | null;
  tastings: Tasting[];
  created_at: string;
  updated_at: string;
  revision: number;
}

export interface VersionDetail extends VersionSummary {
  source_url: string | null;
  result_note: string | null;
  next_change: string | null;
  ingredients: Ingredient[];
  steps: Step[];
  equipment_params: EquipmentParam[];
  media: MediaAsset[];
}

export interface DishCard {
  id: string;
  name: string;
  status: DishStatus;
  tags: string[];
  cover_url: string | null;
  current_version: {
    id: string;
    version_no: number;
    outcome: VersionOutcome;
    change_summary: string;
    time_minutes: number | null;
    equipment: Equipment[];
    tastings: Tasting[];
  } | null;
  last_cooked_at: string | null;
  cook_count: number;
  created_at: string;
  updated_at: string;
  revision: number;
}

export interface CookLog {
  id: string;
  dish_id: string;
  dish_name: string;
  version_id: string;
  version_no: number;
  cooked_by: { id: string; nickname: string };
  cooked_at: string;
  note: string | null;
  created_at: string;
}

export interface DishDetail extends DishCard {
  archived_at: string | null;
  versions: VersionSummary[];
  selected_version: VersionDetail | null;
  cook_logs: CookLog[];
}

export interface Page<T> {
  items: T[];
  total: number;
  page: number;
  page_size: number;
}

export interface Overview {
  space: { id: string; name: string; member_count: number };
  counts: {
    dishes: number;
    versions: number;
    failed_versions: number;
    cooked_this_month: number;
  };
  recent_experiments: DishCard[];
  want_to_remake: DishCard[];
  recent_cook_logs: CookLog[];
  recent_updates: DishCard[];
}

export interface FailedVersionItem {
  id: string;
  dish_id: string;
  dish_name: string;
  version_no: number;
  outcome: "failed";
  change_summary: string;
  result_note: string | null;
  cover_url: string | null;
  tastings: Tasting[];
  created_at: string;
  created_by: { id: string; nickname: string };
}

export interface TonightItem {
  dish: {
    id: string;
    name: string;
    status: DishStatus;
    cover_url: string | null;
    current_version_id: string;
  };
  version_id: string;
  version_no: number;
  outcome: VersionOutcome;
  reason: string;
  reason_codes: string[];
  tags: string[];
}

export interface TonightResponse {
  items: TonightItem[];
  applied_filters: {
    equipment: Equipment | null;
    max_minutes: number | null;
    include_experiment: boolean;
    exclude_count: number;
  };
}

export interface VersionPayload {
  version_title?: string | null;
  source_type: "original" | "adapted";
  source_name?: string | null;
  source_url?: string | null;
  change_summary: string;
  outcome: VersionOutcome;
  result_note?: string | null;
  next_change?: string | null;
  ingredients: Ingredient[];
  steps: Step[];
  equipment: Equipment[];
  equipment_params: EquipmentParam[];
  time_minutes?: number | null;
  servings?: number | null;
  media_ids?: string[];
  tasting?: { score: number; would_repeat: boolean | null; note: string | null } | null;
}
