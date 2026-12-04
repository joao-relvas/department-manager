import type UCDto from "./UCDto"
import type CourseDto from "./CourseDto"


export default class PersonDto {
  id?: number
  name?: string
  username?: string
  type?: string
  curso?: CourseDto | null
  email?: string
  password?: string
  UCs?: UCDto[]
  ucsRegente?: UCDto[]
  ucsAssist?: UCDto[]

  constructor(obj?: Partial<PersonDto>) {
    Object.assign(this, obj)
  }
}
