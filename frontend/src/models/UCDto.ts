import type CourseDto from './CourseDto'
import PersonDto from './PersonDto'

export type StudentUC = {
  id: number | string
  person: {
    name: string
  }
  grade?: number
  status: string
}

export default class UCDto {
  id?: number
  code?: string
  name?: string
  semester?: number
  ects?: number
  cursos?: CourseDto[]
  profRegente?: PersonDto
  profAssist?: PersonDto[]
  students?: StudentUC[]

  constructor(obj?: Partial<UCDto>) {
    Object.assign(this, obj)
  }
}