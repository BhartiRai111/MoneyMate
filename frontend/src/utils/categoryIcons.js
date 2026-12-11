import {
  Briefcase,
  Clapperboard,
  Ellipsis,
  Gift,
  GraduationCap,
  HeartPulse,
  House,
  Laptop,
  PiggyBank,
  Plane,
  Receipt,
  ShoppingBag,
  Store,
  Tag,
  TrendingUp,
  UtensilsCrossed,
} from 'lucide-react'

/** Icons for the default categories by name. Categories you create yourself get the generic tag icon. */
const categoryIcons = {
  Food: UtensilsCrossed,
  Shopping: ShoppingBag,
  Travel: Plane,
  Rent: House,
  Healthcare: HeartPulse,
  Education: GraduationCap,
  Entertainment: Clapperboard,
  Bills: Receipt,
  Other: Ellipsis,
  Salary: Briefcase,
  Freelancing: Laptop,
  Business: Store,
  Investment: TrendingUp,
  Gift,
  Savings: PiggyBank,
}

export const categoryIcon = (name) => categoryIcons[name] ?? Tag
