import type UCDto from "./UCDto";

export default interface CourseDto {
  id?: number;
  code: string;
  name: string;
  duration: number;
  ucs?: UCDto[];
}
