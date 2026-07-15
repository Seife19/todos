export interface Todo {
  id?: number;
  title: string;
  description: string;
  completed: boolean;
  createdDate?: string;
  updatedDate?: string;
}

export interface TodoPayload {
  title: string;
  description: string;
  completed: boolean;
}

export interface PageResponse<T> {
  data: T[];
  page: number;
  size: number;
  totalItems: number;
  totalPages: number;
}
