import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it } from 'vitest';
import { CourseCard } from '../components/fitness/CourseCard';
import { FITNESS_COURSES } from '../data/fitnessCatalog';

describe('CourseCard VIP access state', () => {
  const vipCourse = FITNESS_COURSES.find((c) => c.isVipOnly)!;
  const freeCourse = FITNESS_COURSES.find((c) => !c.isVipOnly)!;

  it('shows VIP locked badge for non-VIP users on VIP course', () => {
    render(
      <MemoryRouter>
        <CourseCard course={vipCourse} isVipUser={false} />
      </MemoryRouter>,
    );
    expect(screen.getByText('VIP 专属')).toBeInTheDocument();
    expect(screen.getByText('VIP 解锁')).toBeInTheDocument();
  });

  it('shows unlocked state when user is VIP or course is free', () => {
    render(
      <MemoryRouter>
        <CourseCard course={vipCourse} isVipUser={true} />
        <CourseCard course={freeCourse} isVipUser={false} />
      </MemoryRouter>,
    );
    expect(screen.getByText('VIP 已解锁')).toBeInTheDocument();
    expect(screen.getByText('免费跟练')).toBeInTheDocument();
    expect(screen.getAllByText('去训练')).toHaveLength(2);
  });
});
