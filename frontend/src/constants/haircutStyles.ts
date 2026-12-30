export interface HaircutStyleOption {
  name: string;
  length: string;
  tag: string;
  description: string;
}

export const HAIRCUT_STYLES: HaircutStyleOption[] = [
  {
    name: 'Mid Skin Fade',
    length: 'Short',
    tag: 'Trending',
    description: 'Clean skin blend around sides with textured length on top.',
  },
  {
    name: 'Classic Taper',
    length: 'Short–Medium',
    tag: 'Classic',
    description: 'Timeless scissor-tapered sides suited for office and formal wear.',
  },
  {
    name: 'Low Fade + Textured Crop',
    length: 'Short',
    tag: 'Modern',
    description: 'Low drop fade paired with a choppy, easy-to-style fringe.',
  },
  {
    name: 'Pompadour / Slick Back',
    length: 'Medium–Long',
    tag: 'Sharp',
    description: 'High-volume swept-back top with clean tapered sides.',
  },
  {
    name: 'Curtain / Middle Part',
    length: 'Medium–Long',
    tag: 'Trending',
    description: 'Flowing middle-part layers for natural movement.',
  },
  {
    name: 'Layered Medium Cut',
    length: 'Medium',
    tag: 'Versatile',
    description: 'Balanced scissor layers that grow out smoothly.',
  },
  {
    name: 'Buzz Cut',
    length: 'Extra Short',
    tag: 'Minimal',
    description: 'Crisp uniform clipper cut with sharp razor line-up.',
  },
  {
    name: "Barber's Choice",
    length: 'Custom',
    tag: 'Consult',
    description: 'Get a personalized recommendation based on your face shape.',
  },
];
